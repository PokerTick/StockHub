import { Controller, Get, Query, Res } from '@nestjs/common';
import { ApiBearerAuth, ApiProduces, ApiTags } from '@nestjs/swagger';
import { UserRole } from '@prisma/client';
import { Response } from 'express';
import { CurrentUser } from '../../common/decorators/current-user.decorator';
import { Roles } from '../../common/decorators/roles.decorator';
import { AuthUser } from '../../common/interfaces/auth-user.interface';
import { ExportCsvQueryDto } from './dto/export-csv-query.dto';
import { ExportService } from './export.service';

@ApiTags('Export')
@ApiBearerAuth('bearer')
@Roles(UserRole.OWNER)
@Controller('export')
export class ExportController {
  constructor(private readonly exportService: ExportService) {}

  @Get('csv')
  @ApiProduces('text/csv')
  async exportCsv(
    @CurrentUser() user: AuthUser,
    @Query() query: ExportCsvQueryDto,
    @Res() res: Response,
  ) {
    const { filename, content } = await this.exportService.generateCsv(
      user,
      query,
    );

    res.setHeader('Content-Type', 'text/csv; charset=utf-8');
    res.setHeader('Content-Disposition', `attachment; filename="${filename}"`);
    res.send(content);
  }
}
