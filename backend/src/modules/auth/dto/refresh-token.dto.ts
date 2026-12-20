import { IsNotEmpty, IsString } from 'class-validator';

export class RefreshTokenDto {
  @IsString({ message: 'Refresh token wajib diisi.' })
  @IsNotEmpty({ message: 'Refresh token wajib diisi.' })
  refreshToken: string;
}
