import { HttpStatus, Injectable } from '@nestjs/common';
import { BusinessTier } from '@prisma/client';
import { AppException } from '../../common/exceptions/app.exception';
import { AuthUser } from '../../common/interfaces/auth-user.interface';
import { PrismaService } from '../../prisma/prisma.service';
import { ExportCsvQueryDto, ExportType } from './dto/export-csv-query.dto';

const UTF8_BOM = '\uFEFF';
const JAKARTA_OFFSET_MS = 7 * 60 * 60 * 1000;
const FREE_RETENTION_MONTHS = 5;

@Injectable()
export class ExportService {
  constructor(private readonly prisma: PrismaService) {}

  async generateCsv(
    currentUser: AuthUser,
    query: ExportCsvQueryDto,
  ): Promise<{ filename: string; content: string }> {
    const todayStamp = this.getTodayJakartaStamp();

    if (query.type === ExportType.STOCK) {
      const csv = await this.buildStockCsv(currentUser.businessId);
      return {
        filename: `stockhub-stock-${todayStamp}.csv`,
        content: UTF8_BOM + csv,
      };
    }

    const csv = await this.buildTransactionsCsv(
      currentUser.businessId,
      currentUser.business.tier,
      query.from,
      query.to,
    );
    return {
      filename: `stockhub-transactions-${todayStamp}.csv`,
      content: UTF8_BOM + csv,
    };
  }

  private async buildStockCsv(businessId: string): Promise<string> {
    const products = await this.prisma.product.findMany({
      where: {
        businessId,
        isDeleted: false,
      },
      include: {
        batches: {
          where: {
            qtyRemaining: { gt: 0 },
            expiryDate: { not: null },
          },
          orderBy: { expiryDate: 'asc' },
          take: 1,
          select: { expiryDate: true },
        },
      },
      orderBy: { name: 'asc' },
    });

    const headers = [
      'Nama Produk',
      'Kategori',
      'Pemasok',
      'Harga Beli (Rp)',
      'Harga Jual (Rp)',
      'Margin Satuan (Rp)',
      'Stok Saat Ini',
      'Batas Minimum',
      'Status Stok',
      'Kedaluwarsa Terdekat',
    ];

    const rows = products.map((p) => {
      const buyPrice = Number(p.buyPrice);
      const sellPrice = Number(p.sellPrice);
      const unitMargin = Number((sellPrice - buyPrice).toFixed(2));
      const status =
        p.cachedTotalStock <= 0
          ? 'Habis'
          : p.cachedTotalStock <= p.lowStockThreshold
            ? 'Menipis'
            : 'Aman';
      const nearestExpiry = p.batches[0]?.expiryDate
        ? p.batches[0].expiryDate.toISOString().slice(0, 10)
        : '';

      return [
        this.escapeTextCell(p.name),
        this.escapeTextCell(p.category ?? ''),
        this.escapeTextCell(p.supplierName ?? ''),
        this.escapeRawCell(buyPrice),
        this.escapeRawCell(sellPrice),
        this.escapeRawCell(unitMargin),
        this.escapeRawCell(p.cachedTotalStock),
        this.escapeRawCell(p.lowStockThreshold),
        this.escapeTextCell(status),
        this.escapeRawCell(nearestExpiry),
      ].join(',');
    });

    return [headers.map((h) => this.escapeRawCell(h)).join(','), ...rows].join(
      '\r\n',
    );
  }

  private async buildTransactionsCsv(
    businessId: string,
    tier: BusinessTier,
    from?: string,
    to?: string,
  ): Promise<string> {
    let startUtc = from ? this.parseStartDateJakartaUtc(from) : undefined;
    const endUtc = to ? this.parseEndDateJakartaUtc(to) : undefined;

    if (startUtc && endUtc && startUtc.getTime() > endUtc.getTime()) {
      throw new AppException(
        HttpStatus.BAD_REQUEST,
        'INVALID_DATE_RANGE',
        'Tanggal mulai tidak boleh lebih besar dari tanggal akhir.',
      );
    }

    if (tier === BusinessTier.FREE) {
      const jakartaNow = new Date(Date.now() + JAKARTA_OFFSET_MS);
      const retentionCutoffUtc = new Date(
        Date.UTC(
          jakartaNow.getUTCFullYear(),
          jakartaNow.getUTCMonth() - FREE_RETENTION_MONTHS,
          jakartaNow.getUTCDate(),
          0,
          0,
          0,
          0,
        ) - JAKARTA_OFFSET_MS,
      );
      if (!startUtc || startUtc.getTime() < retentionCutoffUtc.getTime()) {
        startUtc = retentionCutoffUtc;
      }
    }

    const transactions = await this.prisma.transaction.findMany({
      where: {
        businessId,
        ...(startUtc || endUtc
          ? {
              transactionDate: {
                ...(startUtc ? { gte: startUtc } : {}),
                ...(endUtc ? { lte: endUtc } : {}),
              },
            }
          : {}),
      },
      include: {
        creator: { select: { fullName: true } },
      },
      orderBy: { transactionDate: 'desc' },
    });

    const headers = [
      'Tanggal (WIB)',
      'Tipe',
      'Kategori',
      'Nominal (Rp)',
      'Catatan',
      'Otomatis dari Penjualan',
      'Dicatat Oleh',
    ];

    const rows = transactions.map((tx) => {
      const jakartaDate = new Date(tx.transactionDate.getTime() + JAKARTA_OFFSET_MS)
        .toISOString()
        .replace('T', ' ')
        .slice(0, 19);

      return [
        this.escapeRawCell(jakartaDate),
        this.escapeTextCell(tx.type === 'INCOME' ? 'Pemasukan' : 'Pengeluaran'),
        this.escapeTextCell(tx.category),
        this.escapeRawCell(Number(tx.amount)),
        this.escapeTextCell(tx.note ?? ''),
        this.escapeTextCell(tx.isAutoFromSale ? 'Ya' : 'Tidak'),
        this.escapeTextCell(tx.creator?.fullName ?? ''),
      ].join(',');
    });

    return [headers.map((h) => this.escapeRawCell(h)).join(','), ...rows].join(
      '\r\n',
    );
  }

  private escapeTextCell(value: string): string {
    // Neutralize spreadsheet formula injection on untrusted text cells.
    const safe = /^[=+\-@\t\r]/.test(value) ? `'${value}` : value;
    return this.escapeRawCell(safe);
  }

  private escapeRawCell(value: string | number): string {
    const str = String(value);
    if (/[",\r\n]/.test(str)) {
      return `"${str.replace(/"/g, '""')}"`;
    }
    return str;
  }

  private parseStartDateJakartaUtc(raw: string): Date {
    if (/^\d{4}-\d{2}-\d{2}$/.test(raw)) {
      return new Date(`${raw}T00:00:00.000+07:00`);
    }
    return new Date(raw);
  }

  private parseEndDateJakartaUtc(raw: string): Date {
    if (/^\d{4}-\d{2}-\d{2}$/.test(raw)) {
      return new Date(`${raw}T23:59:59.999+07:00`);
    }
    return new Date(raw);
  }

  private getTodayJakartaStamp(): string {
    return new Date(Date.now() + JAKARTA_OFFSET_MS)
      .toISOString()
      .slice(0, 10)
      .replace(/-/g, '');
  }
}
