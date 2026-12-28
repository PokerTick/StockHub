import { HttpStatus, Injectable } from '@nestjs/common';
import { BusinessType, GuideItemType, GuideStatus } from '@prisma/client';
import { UMKM_GUIDE_STEPS } from '../../common/constants/guide-steps.data';
import { AppException } from '../../common/exceptions/app.exception';
import { AuthUser } from '../../common/interfaces/auth-user.interface';
import { PrismaService } from '../../prisma/prisma.service';
import { GetGuideStepsQueryDto } from './dto/get-guide-steps-query.dto';
import { GetKnowledgeModulesQueryDto } from './dto/get-knowledge-modules-query.dto';
import { UpdateGuideProgressDto } from './dto/update-guide-progress.dto';
import { KNOWLEDGE_MODULES } from './static-content/knowledge-modules.data';

const GUIDE_CONTENT_VERSION = '1.0.0';

@Injectable()
export class GuidesService {
  private readonly validStepKeys: Set<string>;
  private readonly validArticleKeys: Set<string>;

  constructor(private readonly prisma: PrismaService) {
    this.validStepKeys = new Set<string>();
    for (const step of UMKM_GUIDE_STEPS) {
      this.validStepKeys.add(step.id);
      for (const task of step.tasks) {
        this.validStepKeys.add(task.id);
      }
    }
    this.validArticleKeys = new Set(KNOWLEDGE_MODULES.map((m) => m.id));
  }

  async getGuideSteps(currentUser: AuthUser, query: GetGuideStepsQueryDto) {
    const businessType: BusinessType =
      query.businessType ?? currentUser.business.businessType;

    const progressRows = await this.prisma.guideProgress.findMany({
      where: {
        businessId: currentUser.businessId,
        itemType: GuideItemType.STEP,
      },
      select: {
        itemKey: true,
        status: true,
        updatedAt: true,
      },
    });

    const statusMap = new Map<string, GuideStatus>(
      progressRows.map((row) => [row.itemKey, row.status]),
    );

    return this.buildStepsResponse(businessType, statusMap);
  }

  async updateProgress(currentUser: AuthUser, dto: UpdateGuideProgressDto) {
    if (dto.itemType === GuideItemType.STEP && !this.validStepKeys.has(dto.itemKey)) {
      throw new AppException(
        HttpStatus.NOT_FOUND,
        'GUIDE_ITEM_NOT_FOUND',
        'Langkah atau tugas panduan tidak ditemukan.',
      );
    }

    if (
      dto.itemType === GuideItemType.ARTICLE &&
      !this.validArticleKeys.has(dto.itemKey)
    ) {
      throw new AppException(
        HttpStatus.NOT_FOUND,
        'ARTICLE_NOT_FOUND',
        'Artikel modul tidak ditemukan.',
      );
    }

    const saved = await this.prisma.guideProgress.upsert({
      where: {
        businessId_itemType_itemKey: {
          businessId: currentUser.businessId,
          itemType: dto.itemType,
          itemKey: dto.itemKey,
        },
      },
      create: {
        businessId: currentUser.businessId,
        itemType: dto.itemType,
        itemKey: dto.itemKey,
        status: dto.status,
      },
      update: {
        status: dto.status,
      },
    });

    if (dto.itemType === GuideItemType.STEP) {
      const progressRows = await this.prisma.guideProgress.findMany({
        where: {
          businessId: currentUser.businessId,
          itemType: GuideItemType.STEP,
        },
        select: { itemKey: true, status: true },
      });
      const statusMap = new Map<string, GuideStatus>(
        progressRows.map((row) => [row.itemKey, row.status]),
      );
      const summary = this.buildStepsResponse(
        currentUser.business.businessType,
        statusMap,
      );

      return {
        itemType: saved.itemType,
        itemKey: saved.itemKey,
        status: saved.status,
        updatedAt: saved.updatedAt,
        completedSteps: summary.completedSteps,
        totalSteps: summary.totalSteps,
        overallProgressPct: summary.overallProgressPct,
        nextStep: summary.nextStep,
      };
    }

    const completedArticles = await this.prisma.guideProgress.count({
      where: {
        businessId: currentUser.businessId,
        itemType: GuideItemType.ARTICLE,
        status: GuideStatus.SELESAI,
      },
    });

    return {
      itemType: saved.itemType,
      itemKey: saved.itemKey,
      status: saved.status,
      updatedAt: saved.updatedAt,
      completedArticles,
      totalArticles: KNOWLEDGE_MODULES.length,
      overallProgressPct: Math.round(
        (completedArticles / KNOWLEDGE_MODULES.length) * 100,
      ),
    };
  }

  async getKnowledgeModules(
    currentUser: AuthUser,
    query: GetKnowledgeModulesQueryDto,
  ) {
    let selected = KNOWLEDGE_MODULES;

    if (query.moduleId) {
      const found = KNOWLEDGE_MODULES.find((m) => m.id === query.moduleId);
      if (!found) {
        throw new AppException(
          HttpStatus.NOT_FOUND,
          'MODULE_NOT_FOUND',
          'Modul pembelajaran tidak ditemukan.',
        );
      }
      selected = [found];
    } else if (query.category) {
      selected = KNOWLEDGE_MODULES.filter((m) => m.category === query.category);
    }

    const progressRows = await this.prisma.guideProgress.findMany({
      where: {
        businessId: currentUser.businessId,
        itemType: GuideItemType.ARTICLE,
      },
      select: { itemKey: true, status: true },
    });

    const statusMap = new Map<string, GuideStatus>(
      progressRows.map((row) => [row.itemKey, row.status]),
    );

    const modules = selected.map((mod) => {
      const status = statusMap.get(mod.id) ?? GuideStatus.BELUM;
      const isCompleted = status === GuideStatus.SELESAI;
      const progress = isCompleted ? 100 : status === GuideStatus.SEDANG ? 50 : 0;

      return {
        id: mod.id,
        title: mod.title,
        info: mod.info,
        category: mod.category,
        categoryLabel: mod.categoryLabel,
        readTimeMinutes: mod.readTimeMinutes,
        note: mod.note,
        noteText: mod.noteText,
        status,
        isCompleted,
        progress,
        sections: mod.sections,
      };
    });

    const completedCount = modules.filter((m) => m.isCompleted).length;

    return {
      version: GUIDE_CONTENT_VERSION,
      completedCount,
      totalCount: modules.length,
      modules,
    };
  }

  private buildStepsResponse(
    businessType: BusinessType,
    statusMap: Map<string, GuideStatus>,
  ) {
    let totalTasks = 0;
    let doneTasks = 0;
    let completedSteps = 0;
    let nextStep: { id: string; order: number; title: string; summary: string } | null =
      null;

    const steps = UMKM_GUIDE_STEPS.map((step) => {
      totalTasks += step.tasks.length;
      const explicitStepStatus = statusMap.get(step.id);

      const tasks = step.tasks.map((task) => {
        const taskStatus =
          explicitStepStatus === GuideStatus.SELESAI
            ? GuideStatus.SELESAI
            : (statusMap.get(task.id) ?? GuideStatus.BELUM);

        return {
          id: task.id,
          title: task.title,
          status: taskStatus,
          isCompleted: taskStatus === GuideStatus.SELESAI,
        };
      });

      const stepCompletedTasks = tasks.filter((t) => t.isCompleted).length;
      const stepHasInProgress = tasks.some((t) => t.status === GuideStatus.SEDANG);
      doneTasks += stepCompletedTasks;

      let stepStatus: GuideStatus;
      if (stepCompletedTasks === tasks.length) {
        stepStatus = GuideStatus.SELESAI;
        completedSteps += 1;
      } else if (
        stepCompletedTasks > 0 ||
        stepHasInProgress ||
        explicitStepStatus === GuideStatus.SEDANG
      ) {
        stepStatus = GuideStatus.SEDANG;
        if (!nextStep) {
          nextStep = {
            id: step.id,
            order: step.order,
            title: step.title,
            summary: step.summary,
          };
        }
      } else {
        stepStatus = GuideStatus.BELUM;
        if (!nextStep) {
          nextStep = {
            id: step.id,
            order: step.order,
            title: step.title,
            summary: step.summary,
          };
        }
      }

      return {
        id: step.id,
        order: step.order,
        title: step.title,
        summary: step.summary,
        status: stepStatus,
        completedTasks: stepCompletedTasks,
        totalTasks: tasks.length,
        tasks,
      };
    });

    const overallProgressPct =
      totalTasks === 0 ? 0 : Math.round((doneTasks / totalTasks) * 100);

    return {
      version: GUIDE_CONTENT_VERSION,
      businessType,
      completedSteps,
      totalSteps: UMKM_GUIDE_STEPS.length,
      overallProgressPct,
      nextStep,
      steps,
    };
  }
}
