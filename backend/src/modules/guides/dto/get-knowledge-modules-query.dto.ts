import { Transform } from 'class-transformer';
import { IsIn, IsOptional, IsString, MaxLength } from 'class-validator';
import { KnowledgeCategory } from '../static-content/knowledge-modules.data';

const VALID_CATEGORIES: KnowledgeCategory[] = [
  'LEGAL',
  'FINANCE',
  'OPERATIONS',
  'SUPPLY_CHAIN',
  'MARKETING',
  'MANAGEMENT',
];

export class GetKnowledgeModulesQueryDto {
  @IsOptional()
  @Transform(({ value }) => (typeof value === 'string' ? value.trim() : value))
  @IsString()
  @MaxLength(32)
  moduleId?: string;

  @IsOptional()
  @Transform(({ value }) =>
    typeof value === 'string' ? value.trim().toUpperCase() : value,
  )
  @IsIn(VALID_CATEGORIES, {
    message:
      'Kategori harus salah satu dari: LEGAL, FINANCE, OPERATIONS, SUPPLY_CHAIN, MARKETING, atau MANAGEMENT.',
  })
  category?: KnowledgeCategory;
}
