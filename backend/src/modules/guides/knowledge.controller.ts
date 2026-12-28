import { Controller, Get, Query } from '@nestjs/common';
import { ApiBearerAuth, ApiTags } from '@nestjs/swagger';
import { CurrentUser } from '../../common/decorators/current-user.decorator';
import { ResponseMessage } from '../../common/decorators/response-message.decorator';
import { AuthUser } from '../../common/interfaces/auth-user.interface';
import { GetKnowledgeModulesQueryDto } from './dto/get-knowledge-modules-query.dto';
import { GuidesService } from './guides.service';

@ApiTags('Knowledge Modules')
@ApiBearerAuth('bearer')
@Controller('knowledge')
export class KnowledgeController {
  constructor(private readonly guidesService: GuidesService) {}

  @Get('modules')
  @ResponseMessage('Modul pembelajaran berhasil dimuat')
  getModules(
    @CurrentUser() user: AuthUser,
    @Query() query: GetKnowledgeModulesQueryDto,
  ) {
    return this.guidesService.getKnowledgeModules(user, query);
  }
}
