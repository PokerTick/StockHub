import { randomBytes } from 'crypto';
import { HttpStatus, Injectable } from '@nestjs/common';
import {
  MovementType,
  Prisma,
  Product,
  ProductBatch,
  TransactionType,
} from '@prisma/client';
import { AppException } from '../../common/exceptions/app.exception';
import { AuthUser } from '../../common/interfaces/auth-user.interface';
import { PrismaService } from '../../prisma/prisma.service';
import { AdjustBatchDto, BatchAdjustmentReason } from './dto/adjust-batch.dto';
import { CreateProductDto } from './dto/create-product.dto';
import { CreateSaleDto } from './dto/create-sale.dto';
import { ListBatchesQueryDto } from './dto/list-batches-query.dto';
import { ListMovementsQueryDto } from './dto/list-movements-query.dto';
import { ListProductsQueryDto } from './dto/list-products-query.dto';
import { RestockProductDto } from './dto/restock-product.dto';
import { UpdateProductDto } from './dto/update-product.dto';

const JAKARTA_OFFSET_MS = 7 * 60 * 60 * 1000;
const MS_PER_DAY = 24 * 60 * 60 * 1000;
const DANGER_DAYS = 3;
const WARNING_DAYS = 14;

export type StockStatus = 'OUT' | 'LOW' | 'SAFE';
export type ExpiryLevel = 'DANGER' | 'WARNING' | 'SAFE';

export interface SerializedProduct {
  id: string;
  name: string;
  description: string | null;
  category: string | null;
  supplierName: string | null;
  buyPrice: number;
  sellPrice: number;
  unitMargin: number;
  lowStockThreshold: number;
  cachedTotalStock: number;
  imageUrl: string | null;
  stockStatus: StockStatus;
  nearestExpiryDate: string | null;
  expiryLevel: ExpiryLevel | null;
  createdAt: Date;
  updatedAt: Date;
}

export interface SerializedBatch {
  id: string;
  productId: string;
  batchCode: string;
  qtyInitial: number;
  qtyRemaining: number;
  expiryDate: string | null;
  daysLeft: number | null;
  expiryLevel: ExpiryLevel | null;
  receivedAt: Date;
}

interface LockedProductRow {
  id: string;
  name: string;
  sell_price: string | number;
  low_stock_threshold: number;
  cached_total_stock: number;
}

interface LockedBatchRow {
  id: string;
  batch_code: string;
  qty_remaining: number;
  expiry_date: Date | string | null;
}

@Injectable()
export class InventoryService {
  constructor(private readonly prisma: PrismaService) {}

  async listProducts(currentUser: AuthUser, query: ListProductsQueryDto) {
    const where: Prisma.ProductWhereInput = {
      businessId: currentUser.businessId,
      isDeleted: false,
      ...(query.category
        ? { category: { equals: query.category, mode: 'insensitive' } }
        : {}),
      ...(query.supplier
        ? { supplierName: { contains: query.supplier, mode: 'insensitive' } }
        : {}),
      ...(query.search
        ? {
            OR: [
              { name: { contains: query.search, mode: 'insensitive' } },
              { description: { contains: query.search, mode: 'insensitive' } },
              { category: { contains: query.search, mode: 'insensitive' } },
              { supplierName: { contains: query.search, mode: 'insensitive' } },
            ],
          }
        : {}),
    };

    const products = await this.prisma.product.findMany({
      where,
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
      orderBy: [{ name: 'asc' }],
    });

    const todayJakartaUtc = this.getTodayJakartaUtcDate();

    let serialized = products.map((product) =>
      this.serializeProduct(
        product,
        product.batches[0]?.expiryDate ?? null,
        todayJakartaUtc,
      ),
    );

    if (query.status) {
      serialized = serialized.filter((item) => item.stockStatus === query.status);
    }

    return {
      items: serialized,
      total: serialized.length,
    };
  }

  async getProduct(currentUser: AuthUser, productId: string) {
    const product = await this.prisma.product.findFirst({
      where: {
        id: productId,
        businessId: currentUser.businessId,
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
    });

    if (!product) {
      throw this.productNotFound();
    }

    return this.serializeProduct(
      product,
      product.batches[0]?.expiryDate ?? null,
      this.getTodayJakartaUtcDate(),
    );
  }

  async createProduct(currentUser: AuthUser, dto: CreateProductDto) {
    const initialStock = dto.initialStock ?? 0;
    const expiryDate = dto.initialExpiryDate
      ? this.parseDateOnly(dto.initialExpiryDate)
      : null;

    const created = await this.prisma.$transaction(async (tx) => {
      const product = await tx.product.create({
        data: {
          businessId: currentUser.businessId,
          name: dto.name,
          description: dto.description ?? null,
          category: dto.category ?? null,
          supplierName: dto.supplierName ?? null,
          buyPrice: dto.buyPrice,
          sellPrice: dto.sellPrice,
          lowStockThreshold: dto.lowStockThreshold ?? 5,
          cachedTotalStock: initialStock,
          imageUrl: dto.imageUrl ?? null,
        },
      });

      if (initialStock > 0) {
        const batch = await tx.productBatch.create({
          data: {
            productId: product.id,
            businessId: currentUser.businessId,
            batchCode: dto.initialBatchCode || this.generateBatchCode(),
            qtyInitial: initialStock,
            qtyRemaining: initialStock,
            expiryDate,
          },
        });

        await tx.stockMovement.create({
          data: {
            businessId: currentUser.businessId,
            productId: product.id,
            batchId: batch.id,
            movementType: MovementType.RESTOCK,
            qtyChange: initialStock,
          },
        });
      }

      return product;
    });

    return this.serializeProduct(
      created,
      initialStock > 0 ? expiryDate : null,
      this.getTodayJakartaUtcDate(),
    );
  }

  async updateProduct(
    currentUser: AuthUser,
    productId: string,
    dto: UpdateProductDto,
  ) {
    const existing = await this.prisma.product.findFirst({
      where: {
        id: productId,
        businessId: currentUser.businessId,
        isDeleted: false,
      },
      select: { id: true },
    });

    if (!existing) {
      throw this.productNotFound();
    }

    const updated = await this.prisma.product.update({
      where: { id: existing.id },
      data: {
        ...(dto.name !== undefined ? { name: dto.name } : {}),
        ...(dto.description !== undefined ? { description: dto.description } : {}),
        ...(dto.category !== undefined ? { category: dto.category } : {}),
        ...(dto.supplierName !== undefined ? { supplierName: dto.supplierName } : {}),
        ...(dto.buyPrice !== undefined ? { buyPrice: dto.buyPrice } : {}),
        ...(dto.sellPrice !== undefined ? { sellPrice: dto.sellPrice } : {}),
        ...(dto.lowStockThreshold !== undefined
          ? { lowStockThreshold: dto.lowStockThreshold }
          : {}),
        ...(dto.imageUrl !== undefined ? { imageUrl: dto.imageUrl } : {}),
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
    });

    return this.serializeProduct(
      updated,
      updated.batches[0]?.expiryDate ?? null,
      this.getTodayJakartaUtcDate(),
    );
  }

  async softDeleteProduct(currentUser: AuthUser, productId: string) {
    const existing = await this.prisma.product.findFirst({
      where: {
        id: productId,
        businessId: currentUser.businessId,
        isDeleted: false,
      },
      select: { id: true },
    });

    if (!existing) {
      throw this.productNotFound();
    }

    await this.prisma.product.update({
      where: { id: existing.id },
      data: { isDeleted: true },
    });

    return {
      deletedId: existing.id,
      isDeleted: true,
    };
  }

  async restockProduct(
    currentUser: AuthUser,
    productId: string,
    dto: RestockProductDto,
  ) {
    const expiryDate = dto.expiryDate ? this.parseDateOnly(dto.expiryDate) : null;
    const batchCode = dto.batchCode || this.generateBatchCode();

    const result = await this.prisma.$transaction(async (tx) => {
      const product = await tx.product.findFirst({
        where: {
          id: productId,
          businessId: currentUser.businessId,
          isDeleted: false,
        },
      });

      if (!product) {
        throw this.productNotFound();
      }

      const batch = await tx.productBatch.create({
        data: {
          productId: product.id,
          businessId: currentUser.businessId,
          batchCode,
          qtyInitial: dto.quantity,
          qtyRemaining: dto.quantity,
          expiryDate,
        },
      });

      await tx.stockMovement.create({
        data: {
          businessId: currentUser.businessId,
          productId: product.id,
          batchId: batch.id,
          movementType: MovementType.RESTOCK,
          qtyChange: dto.quantity,
        },
      });

      const updatedProduct = await tx.product.update({
        where: { id: product.id },
        data: {
          cachedTotalStock: { increment: dto.quantity },
        },
      });

      return { batch, updatedProduct };
    });

    const todayJakartaUtc = this.getTodayJakartaUtcDate();

    return {
      batch: this.serializeBatch(result.batch, todayJakartaUtc),
      remainingProductStock: result.updatedProduct.cachedTotalStock,
      stockStatus: this.computeStockStatus(
        result.updatedProduct.cachedTotalStock,
        result.updatedProduct.lowStockThreshold,
      ),
    };
  }

  async listProductBatches(currentUser: AuthUser, productId: string) {
    const product = await this.prisma.product.findFirst({
      where: {
        id: productId,
        businessId: currentUser.businessId,
        isDeleted: false,
      },
      select: { id: true, name: true, cachedTotalStock: true },
    });

    if (!product) {
      throw this.productNotFound();
    }

    const batches = await this.prisma.productBatch.findMany({
      where: {
        productId: product.id,
        businessId: currentUser.businessId,
        qtyRemaining: { gt: 0 },
      },
      orderBy: [{ expiryDate: { sort: 'asc', nulls: 'last' } }, { receivedAt: 'asc' }],
    });

    const todayJakartaUtc = this.getTodayJakartaUtcDate();

    return {
      productId: product.id,
      productName: product.name,
      totalStock: product.cachedTotalStock,
      items: batches.map((batch) => this.serializeBatch(batch, todayJakartaUtc)),
    };
  }

  async listAllBatches(currentUser: AuthUser, query: ListBatchesQueryDto) {
    const batches = await this.prisma.productBatch.findMany({
      where: {
        businessId: currentUser.businessId,
        ...(query.productId ? { productId: query.productId } : {}),
        ...(query.includeEmpty ? {} : { qtyRemaining: { gt: 0 } }),
        product: { isDeleted: false },
      },
      include: {
        product: {
          select: { name: true, category: true },
        },
      },
      orderBy: [{ expiryDate: { sort: 'asc', nulls: 'last' } }, { receivedAt: 'asc' }],
    });

    const todayJakartaUtc = this.getTodayJakartaUtcDate();

    let items = batches.map((batch) => ({
      ...this.serializeBatch(batch, todayJakartaUtc),
      productName: batch.product.name,
      productCategory: batch.product.category,
    }));

    if (query.expiryLevel) {
      items = items.filter((item) => item.expiryLevel === query.expiryLevel);
    }

    return {
      items,
      total: items.length,
    };
  }

  async adjustBatch(
    currentUser: AuthUser,
    batchId: string,
    dto: AdjustBatchDto,
  ) {
    const reason = dto.reason ?? BatchAdjustmentReason.ADJUSTMENT;

    const result = await this.prisma.$transaction(async (tx) => {
      const batch = await tx.productBatch.findFirst({
        where: {
          id: batchId,
          businessId: currentUser.businessId,
          product: { isDeleted: false },
        },
        include: {
          product: true,
        },
      });

      if (!batch) {
        throw new AppException(
          HttpStatus.NOT_FOUND,
          'BATCH_NOT_FOUND',
          'Batch produk tidak ditemukan.',
        );
      }

      const qtyDelta = dto.newQtyRemaining - batch.qtyRemaining;

      if (reason === BatchAdjustmentReason.EXPIRED && qtyDelta > 0) {
        throw new AppException(
          HttpStatus.BAD_REQUEST,
          'INVALID_EXPIRY_ADJUSTMENT',
          'Penghapusan stok kedaluwarsa tidak dapat menambah jumlah stok.',
        );
      }

      if (qtyDelta === 0) {
        return {
          batch,
          updatedProduct: batch.product,
          qtyDelta: 0,
        };
      }

      const updatedBatch = await tx.productBatch.update({
        where: { id: batch.id },
        data: { qtyRemaining: dto.newQtyRemaining },
      });

      const nextTotalStock = Math.max(0, batch.product.cachedTotalStock + qtyDelta);

      const updatedProduct = await tx.product.update({
        where: { id: batch.productId },
        data: { cachedTotalStock: nextTotalStock },
      });

      await tx.stockMovement.create({
        data: {
          businessId: currentUser.businessId,
          productId: batch.productId,
          batchId: batch.id,
          movementType:
            reason === BatchAdjustmentReason.EXPIRED
              ? MovementType.EXPIRED
              : MovementType.ADJUSTMENT,
          qtyChange: qtyDelta,
        },
      });

      return {
        batch: updatedBatch,
        updatedProduct,
        qtyDelta,
      };
    });

    return {
      batch: this.serializeBatch(result.batch, this.getTodayJakartaUtcDate()),
      qtyChange: result.qtyDelta,
      remainingProductStock: result.updatedProduct.cachedTotalStock,
      stockStatus: this.computeStockStatus(
        result.updatedProduct.cachedTotalStock,
        result.updatedProduct.lowStockThreshold,
      ),
    };
  }

  async listMovements(currentUser: AuthUser, query: ListMovementsQueryDto) {
    const movements = await this.prisma.stockMovement.findMany({
      where: {
        businessId: currentUser.businessId,
        ...(query.productId ? { productId: query.productId } : {}),
        ...(query.type ? { movementType: query.type } : {}),
      },
      include: {
        product: { select: { name: true } },
        batch: { select: { batchCode: true, expiryDate: true } },
      },
      orderBy: { createdAt: 'desc' },
      take: query.limit ?? 50,
    });

    return {
      items: movements.map((m) => ({
        id: m.id,
        productId: m.productId,
        productName: m.product.name,
        batchId: m.batchId,
        batchCode: m.batch.batchCode,
        batchExpiryDate: this.formatDateOnly(m.batch.expiryDate),
        transactionId: m.transactionId,
        movementType: m.movementType,
        qtyChange: m.qtyChange,
        createdAt: m.createdAt,
      })),
      total: movements.length,
    };
  }

  /**
   * Executes an atomic PostgreSQL transaction with row-level locking (SELECT ... FOR UPDATE)
   * to deduct inventory in strict FEFO/FIFO order and record the linked INCOME transaction.
   */
  async recordSale(currentUser: AuthUser, dto: CreateSaleDto) {
    return this.prisma.$transaction(async (tx) => {
      const productRows = await tx.$queryRaw<LockedProductRow[]>(Prisma.sql`
        SELECT id, name, sell_price, low_stock_threshold, cached_total_stock
        FROM products
        WHERE id = ${dto.productId}::uuid
          AND business_id = ${currentUser.businessId}::uuid
          AND is_deleted = false
        FOR UPDATE
      `);

      const product = productRows[0];
      if (!product) {
        throw this.productNotFound();
      }

      const batches = await tx.$queryRaw<LockedBatchRow[]>(Prisma.sql`
        SELECT id, batch_code, qty_remaining, expiry_date
        FROM product_batches
        WHERE product_id = ${product.id}::uuid
          AND business_id = ${currentUser.businessId}::uuid
          AND qty_remaining > 0
        ORDER BY expiry_date ASC NULLS LAST, received_at ASC
        FOR UPDATE
      `);

      const totalAvailable = batches.reduce(
        (sum, b) => sum + Number(b.qty_remaining),
        0,
      );

      if (totalAvailable < dto.quantity) {
        throw new AppException(
          HttpStatus.CONFLICT,
          'INSUFFICIENT_STOCK',
          `Stok ${product.name} tidak mencukupi. Tersedia: ${totalAvailable}, diminta: ${dto.quantity}.`,
        );
      }

      const sellPrice = Number(product.sell_price);
      const revenueRecorded = Number((sellPrice * dto.quantity).toFixed(2));
      const remainingProductStock = totalAvailable - dto.quantity;

      const transaction = await tx.transaction.create({
        data: {
          businessId: currentUser.businessId,
          createdBy: currentUser.id,
          type: TransactionType.INCOME,
          category: 'Penjualan',
          amount: revenueRecorded,
          note: dto.note ?? `Penjualan ${product.name} (${dto.quantity})`,
          isAutoFromSale: true,
        },
      });

      let remainingToDeduct = dto.quantity;
      const batchesDeducted: Array<{
        batchId: string;
        batchCode: string;
        expiryDate: string | null;
        qtyDeducted: number;
      }> = [];

      for (const batch of batches) {
        if (remainingToDeduct <= 0) break;

        const batchAvailable = Number(batch.qty_remaining);
        const deductQty = Math.min(batchAvailable, remainingToDeduct);

        await tx.productBatch.update({
          where: { id: batch.id },
          data: { qtyRemaining: batchAvailable - deductQty },
        });

        await tx.stockMovement.create({
          data: {
            businessId: currentUser.businessId,
            productId: product.id,
            batchId: batch.id,
            transactionId: transaction.id,
            movementType: MovementType.SALE,
            qtyChange: -deductQty,
          },
        });

        batchesDeducted.push({
          batchId: batch.id,
          batchCode: batch.batch_code,
          expiryDate: this.formatDateOnly(batch.expiry_date),
          qtyDeducted: deductQty,
        });

        remainingToDeduct -= deductQty;
      }

      await tx.product.update({
        where: { id: product.id },
        data: { cachedTotalStock: remainingProductStock },
      });

      const lowStockTriggered =
        remainingProductStock <= Number(product.low_stock_threshold);

      return {
        transactionId: transaction.id,
        revenueRecorded,
        remainingProductStock,
        lowStockTriggered,
        batchesDeducted,
      };
    });
  }

  private productNotFound(): AppException {
    return new AppException(
      HttpStatus.NOT_FOUND,
      'PRODUCT_NOT_FOUND',
      'Produk tidak ditemukan.',
    );
  }

  private computeStockStatus(stock: number, threshold: number): StockStatus {
    if (stock <= 0) return 'OUT';
    if (stock <= threshold) return 'LOW';
    return 'SAFE';
  }

  private computeExpiryInfo(
    expiryDate: Date | string | null,
    todayJakartaUtc: Date,
  ): { expiryDate: string | null; daysLeft: number | null; expiryLevel: ExpiryLevel | null } {
    const formatted = this.formatDateOnly(expiryDate);
    if (!formatted) {
      return { expiryDate: null, daysLeft: null, expiryLevel: null };
    }

    const expiryUtc = this.parseDateOnly(formatted);
    const daysLeft = Math.floor(
      (expiryUtc.getTime() - todayJakartaUtc.getTime()) / MS_PER_DAY,
    );

    let expiryLevel: ExpiryLevel;
    if (daysLeft <= DANGER_DAYS) {
      expiryLevel = 'DANGER';
    } else if (daysLeft <= WARNING_DAYS) {
      expiryLevel = 'WARNING';
    } else {
      expiryLevel = 'SAFE';
    }

    return { expiryDate: formatted, daysLeft, expiryLevel };
  }

  private serializeProduct(
    product: Product,
    nearestExpiry: Date | string | null,
    todayJakartaUtc: Date,
  ): SerializedProduct {
    const buyPrice = Number(product.buyPrice);
    const sellPrice = Number(product.sellPrice);
    const expiryInfo = this.computeExpiryInfo(nearestExpiry, todayJakartaUtc);

    return {
      id: product.id,
      name: product.name,
      description: product.description,
      category: product.category,
      supplierName: product.supplierName,
      buyPrice,
      sellPrice,
      unitMargin: Number((sellPrice - buyPrice).toFixed(2)),
      lowStockThreshold: product.lowStockThreshold,
      cachedTotalStock: product.cachedTotalStock,
      imageUrl: product.imageUrl,
      stockStatus: this.computeStockStatus(
        product.cachedTotalStock,
        product.lowStockThreshold,
      ),
      nearestExpiryDate: expiryInfo.expiryDate,
      expiryLevel: expiryInfo.expiryLevel,
      createdAt: product.createdAt,
      updatedAt: product.updatedAt,
    };
  }

  private serializeBatch(
    batch: ProductBatch,
    todayJakartaUtc: Date,
  ): SerializedBatch {
    const expiryInfo = this.computeExpiryInfo(batch.expiryDate, todayJakartaUtc);
    return {
      id: batch.id,
      productId: batch.productId,
      batchCode: batch.batchCode,
      qtyInitial: batch.qtyInitial,
      qtyRemaining: batch.qtyRemaining,
      expiryDate: expiryInfo.expiryDate,
      daysLeft: expiryInfo.daysLeft,
      expiryLevel: expiryInfo.expiryLevel,
      receivedAt: batch.receivedAt,
    };
  }

  private parseDateOnly(dateString: string): Date {
    const datePart = dateString.slice(0, 10);
    return new Date(`${datePart}T00:00:00.000Z`);
  }

  private formatDateOnly(value: Date | string | null): string | null {
    if (!value) return null;
    if (value instanceof Date) {
      return value.toISOString().slice(0, 10);
    }
    return String(value).slice(0, 10);
  }

  private getTodayJakartaUtcDate(): Date {
    const jakartaNow = new Date(Date.now() + JAKARTA_OFFSET_MS);
    return new Date(
      Date.UTC(
        jakartaNow.getUTCFullYear(),
        jakartaNow.getUTCMonth(),
        jakartaNow.getUTCDate(),
      ),
    );
  }

  private generateBatchCode(): string {
    const today = this.getTodayJakartaUtcDate().toISOString().slice(0, 10).replace(/-/g, '');
    const suffix = randomBytes(2).toString('hex').toUpperCase();
    return `B-${today}-${suffix}`;
  }
}
