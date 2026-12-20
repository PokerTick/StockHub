import { Body, Controller, Get, Patch, Query } from '@nestjs/common';
import { ApiBearerAuth, ApiTags } from '@nestjs/swagger';
import { CurrentUser } from '../../common/decorators/current-user.decorator';
import { ResponseMessage } from '../../common/decorators/response-message.decorator';
import { AuthUser } from '../../common/interfaces/auth-user.interface';
import { GetGuideStepsQueryDto } from './dto/get-guide-steps-query.dto';
import { UpdateGuideProgressDto } from './dto/update-guide-progress.dto';
import { GuidesService } from './guides.service';

@ApiTags('UMKM Guides')
@ApiBearerAuth('bearer')
@Controller('guides')
export class GuidesController {
  constructor(private readonly guidesService: GuidesService) {}

  @Get('steps')
  @ResponseMessage('Panduan langkah UMKM berhasil dimuat')
  getSteps(
    @CurrentUser() user: AuthUser,
    @Query() query: GetGuideStepsQueryDto,
  ) {
    return this.guidesService.getGuideSteps(user, query);
  }

  @Patch('progress')
  @ResponseMessage('Progres panduan berhasil diperbarui')
  updateProgress(
    @CurrentUser() user: AuthUser,
    @Body() dto: UpdateGuideProgressDto,
  ) {
    return this.guidesService.updateProgress(user, dto);
  }
}
