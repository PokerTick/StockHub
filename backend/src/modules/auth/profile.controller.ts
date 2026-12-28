import { Body, Controller, Delete, Get, Patch } from '@nestjs/common';
import { ApiBearerAuth, ApiTags } from '@nestjs/swagger';
import { UserRole } from '@prisma/client';
import { CurrentUser } from '../../common/decorators/current-user.decorator';
import { ResponseMessage } from '../../common/decorators/response-message.decorator';
import { Roles } from '../../common/decorators/roles.decorator';
import { AuthUser } from '../../common/interfaces/auth-user.interface';
import { AuthService } from './auth.service';
import { OnboardingDto } from './dto/onboarding.dto';
import { UpdateProfileDto } from './dto/update-profile.dto';

@ApiTags('Profile')
@ApiBearerAuth('bearer')
@Controller('profile')
export class ProfileController {
  constructor(private readonly authService: AuthService) {}

  @Get()
  @ResponseMessage('Profil berhasil dimuat')
  getProfile(@CurrentUser() user: AuthUser) {
    return this.authService.getProfile(user);
  }

  @Patch('onboarding')
  @Roles(UserRole.OWNER)
  @ResponseMessage('Profil usaha berhasil diperbarui')
  completeOnboarding(
    @CurrentUser() user: AuthUser,
    @Body() dto: OnboardingDto,
  ) {
    return this.authService.completeOnboarding(user, dto);
  }

  @Patch()
  @ResponseMessage('Profil berhasil diperbarui')
  updateProfile(
    @CurrentUser() user: AuthUser,
    @Body() dto: UpdateProfileDto,
  ) {
    return this.authService.updateProfile(user, dto);
  }

  @Delete()
  @ResponseMessage('Akun dan data berhasil dihapus')
  deleteAccount(@CurrentUser() user: AuthUser) {
    return this.authService.deleteAccount(user);
  }
}
