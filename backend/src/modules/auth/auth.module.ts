import { Module } from '@nestjs/common';
import { AuthController } from './auth.controller';
import { AuthService } from './auth.service';
import { BusinessController } from './business.controller';
import { ProfileController } from './profile.controller';

@Module({
  controllers: [AuthController, ProfileController, BusinessController],
  providers: [AuthService],
  exports: [AuthService],
})
export class AuthModule {}
