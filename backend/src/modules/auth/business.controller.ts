import {
  Body,
  Controller,
  Delete,
  Get,
  HttpCode,
  HttpStatus,
  Param,
  ParseUUIDPipe,
  Post,
} from '@nestjs/common';
import { ApiBearerAuth, ApiTags } from '@nestjs/swagger';
import { UserRole } from '@prisma/client';
import { CurrentUser } from '../../common/decorators/current-user.decorator';
import { ResponseMessage } from '../../common/decorators/response-message.decorator';
import { Roles } from '../../common/decorators/roles.decorator';
import { AuthUser } from '../../common/interfaces/auth-user.interface';
import { AuthService } from './auth.service';
import { CreateStaffDto } from './dto/create-staff.dto';

@ApiTags('Business Staff (Owner)')
@ApiBearerAuth('bearer')
@Controller('business/staff')
@Roles(UserRole.OWNER)
export class BusinessController {
  constructor(private readonly authService: AuthService) {}

  @Get()
  @ResponseMessage('Daftar staf berhasil dimuat')
  listStaff(@CurrentUser() owner: AuthUser) {
    return this.authService.listStaff(owner);
  }

  @Post()
  @HttpCode(HttpStatus.CREATED)
  @ResponseMessage('Akun staf berhasil dibuat')
  createStaff(
    @CurrentUser() owner: AuthUser,
    @Body() dto: CreateStaffDto,
  ) {
    return this.authService.createStaff(owner, dto);
  }

  @Delete(':id')
  @ResponseMessage('Akun staf berhasil dihapus')
  deleteStaff(
    @CurrentUser() owner: AuthUser,
    @Param('id', new ParseUUIDPipe()) staffId: string,
  ) {
    return this.authService.deleteStaff(owner, staffId);
  }
}
