import { Module } from '@nestjs/common';
import { GuidesController } from './guides.controller';
import { GuidesService } from './guides.service';
import { KnowledgeController } from './knowledge.controller';

@Module({
  controllers: [GuidesController, KnowledgeController],
  providers: [GuidesService],
  exports: [GuidesService],
})
export class GuidesModule {}
