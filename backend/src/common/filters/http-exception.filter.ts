import {
  ArgumentsHost,
  Catch,
  ExceptionFilter,
  HttpException,
  HttpStatus,
  Logger,
} from '@nestjs/common';
import { ThrottlerException } from '@nestjs/throttler';
import { Response } from 'express';
import { AppException } from '../exceptions/app.exception';

interface ErrorPayload {
  code: string;
  message: string;
  details?: unknown;
}

@Catch()
export class HttpExceptionFilter implements ExceptionFilter {
  private readonly logger = new Logger(HttpExceptionFilter.name);

  catch(exception: unknown, host: ArgumentsHost): void {
    const ctx = host.switchToHttp();
    const response = ctx.getResponse<Response>();

    if (exception instanceof AppException) {
      const error: ErrorPayload = {
        code: exception.code,
        message: exception.message,
        ...(exception.details !== undefined ? { details: exception.details } : {}),
      };
      response.status(exception.getStatus()).json({
        success: false,
        error,
      });
      return;
    }

    if (exception instanceof ThrottlerException) {
      response.status(HttpStatus.TOO_MANY_REQUESTS).json({
        success: false,
        error: {
          code: 'RATE_LIMIT_EXCEEDED',
          message: 'Terlalu banyak percobaan. Silakan tunggu sebentar dan coba lagi.',
        },
      });
      return;
    }

    if (exception instanceof HttpException) {
      const status = exception.getStatus();
      const rawResponse = exception.getResponse();

      if (typeof rawResponse === 'object' && rawResponse !== null) {
        const body = rawResponse as {
          code?: string;
          message?: string | string[];
          error?: string;
        };

        if (Array.isArray(body.message)) {
          response.status(status).json({
            success: false,
            error: {
              code: body.code ?? this.defaultCodeForStatus(status),
              message: body.message[0] ?? 'Data yang dikirim tidak valid.',
              details: body.message,
            },
          });
          return;
        }

        response.status(status).json({
          success: false,
          error: {
            code: body.code ?? this.defaultCodeForStatus(status),
            message: body.message ?? this.defaultMessageForStatus(status),
          },
        });
        return;
      }

      response.status(status).json({
        success: false,
        error: {
          code: this.defaultCodeForStatus(status),
          message:
            typeof rawResponse === 'string'
              ? rawResponse
              : this.defaultMessageForStatus(status),
        },
      });
      return;
    }

    this.logger.error(
      'Unhandled exception',
      exception instanceof Error ? exception.stack : String(exception),
    );

    response.status(HttpStatus.INTERNAL_SERVER_ERROR).json({
      success: false,
      error: {
        code: 'INTERNAL_SERVER_ERROR',
        message: 'Terjadi kesalahan pada server. Silakan coba lagi nanti.',
      },
    });
  }

  private defaultCodeForStatus(status: number): string {
    switch (status) {
      case HttpStatus.BAD_REQUEST:
        return 'VALIDATION_ERROR';
      case HttpStatus.UNAUTHORIZED:
        return 'UNAUTHORIZED';
      case HttpStatus.PAYMENT_REQUIRED:
        return 'TIER_LIMIT_EXCEEDED';
      case HttpStatus.FORBIDDEN:
        return 'FORBIDDEN';
      case HttpStatus.NOT_FOUND:
        return 'NOT_FOUND';
      case HttpStatus.CONFLICT:
        return 'CONFLICT';
      case HttpStatus.TOO_MANY_REQUESTS:
        return 'RATE_LIMIT_EXCEEDED';
      default:
        return 'HTTP_ERROR';
    }
  }

  private defaultMessageForStatus(status: number): string {
    switch (status) {
      case HttpStatus.BAD_REQUEST:
        return 'Permintaan tidak valid.';
      case HttpStatus.UNAUTHORIZED:
        return 'Autentikasi diperlukan.';
      case HttpStatus.FORBIDDEN:
        return 'Akses ditolak.';
      case HttpStatus.NOT_FOUND:
        return 'Data tidak ditemukan.';
      case HttpStatus.CONFLICT:
        return 'Terjadi konflik data.';
      default:
        return 'Terjadi kesalahan pada server.';
    }
  }
}
