import { BusinessTier, BusinessType, UserRole } from '@prisma/client';

export interface AuthUser {
  id: string;
  businessId: string;
  fullName: string;
  email: string | null;
  phone: string | null;
  avatarUrl: string | null;
  role: UserRole;
  pdpConsentAt: Date | null;
  business: {
    id: string;
    name: string;
    businessType: BusinessType;
    hasExistingBusiness: boolean | null;
    tier: BusinessTier;
    dailyTxLimit: number;
    createdAt: Date;
  };
}
