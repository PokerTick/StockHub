import { Injectable, InternalServerErrorException } from '@nestjs/common';
import { ConfigService } from '@nestjs/config';
import { createClient, SupabaseClient, User as SupabaseAuthUser, Session } from '@supabase/supabase-js';

export interface CreateSupabaseUserInput {
  email: string;
  password: string;
  userMetadata?: Record<string, unknown>;
}

export interface SupabaseSignInResult {
  user: SupabaseAuthUser;
  session: Session;
}

@Injectable()
export class SupabaseService {
  private adminClient: SupabaseClient | null = null;
  private anonClient: SupabaseClient | null = null;

  constructor(private readonly configService: ConfigService) {}

  private getAdminClient(): SupabaseClient {
    if (!this.adminClient) {
      const url = this.configService.get<string>('SUPABASE_URL');
      const serviceRoleKey = this.configService.get<string>(
        'SUPABASE_SERVICE_ROLE_KEY',
      );
      if (!url || !serviceRoleKey) {
        throw new InternalServerErrorException(
          'Konfigurasi Supabase server belum lengkap (SUPABASE_URL / SUPABASE_SERVICE_ROLE_KEY)',
        );
      }
      this.adminClient = createClient(url, serviceRoleKey, {
        auth: {
          autoRefreshToken: false,
          persistSession: false,
        },
      });
    }
    return this.adminClient;
  }

  private getAnonClient(): SupabaseClient {
    if (!this.anonClient) {
      const url = this.configService.get<string>('SUPABASE_URL');
      const anonKey = this.configService.get<string>('SUPABASE_ANON_KEY');
      if (!url || !anonKey) {
        throw new InternalServerErrorException(
          'Konfigurasi Supabase client belum lengkap (SUPABASE_URL / SUPABASE_ANON_KEY)',
        );
      }
      this.anonClient = createClient(url, anonKey, {
        auth: {
          autoRefreshToken: false,
          persistSession: false,
        },
      });
    }
    return this.anonClient;
  }

  async createAuthUser(input: CreateSupabaseUserInput): Promise<SupabaseAuthUser> {
    const { data, error } = await this.getAdminClient().auth.admin.createUser({
      email: input.email,
      password: input.password,
      email_confirm: true,
      user_metadata: input.userMetadata,
    });

    if (error || !data.user) {
      throw error ?? new Error('Gagal membuat akun autentikasi');
    }

    return data.user;
  }

  async deleteAuthUser(userId: string): Promise<void> {
    const { error } = await this.getAdminClient().auth.admin.deleteUser(userId);
    if (error) {
      throw error;
    }
  }

  async signInWithPassword(
    email: string,
    password: string,
  ): Promise<SupabaseSignInResult | null> {
    const { data, error } = await this.getAnonClient().auth.signInWithPassword({
      email,
      password,
    });

    if (error || !data.user || !data.session) {
      return null;
    }

    return { user: data.user, session: data.session };
  }

  async refreshSession(refreshToken: string): Promise<Session | null> {
    const { data, error } = await this.getAnonClient().auth.refreshSession({
      refresh_token: refreshToken,
    });

    if (error || !data.session) {
      return null;
    }

    return data.session;
  }

  async verifyAccessToken(accessToken: string): Promise<SupabaseAuthUser | null> {
    const { data, error } = await this.getAdminClient().auth.getUser(accessToken);

    if (error || !data.user) {
      return null;
    }

    return data.user;
  }

  async signOutUser(accessToken: string): Promise<void> {
    const { error } = await this.getAdminClient().auth.admin.signOut(
      accessToken,
      'local',
    );
    if (error) {
      // Non-fatal: token may already be expired or signed out.
      return;
    }
  }
}
