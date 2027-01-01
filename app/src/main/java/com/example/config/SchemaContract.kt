package com.example.config

/**
 * Single source of truth for ReelCraft database schema names & column contracts.
 * Every screen (Supabase Panel, Templates, Usage Ledger) reads from SchemaContract
 * so Admin and Customer App never mismatch table or column identifiers.
 */
object SchemaContract {

    const val TABLE_TEMPLATES = "templates"
    const val TABLE_USER_PROFILES = "user_profiles"
    const val TABLE_WALLETS = "wallets"
    const val TABLE_REELS = "reels"
    const val TABLE_AI_USAGE_LOGS = "ai_usage_logs"
    const val TABLE_APP_CONFIG = "app_config"
    const val TABLE_ADMIN_AUDIT_LOGS = "admin_audit_logs"
    const val TABLE_PAYMENTS = "payments"
    const val TABLE_REGION_STATS = "region_stats"
    const val TABLE_USER_DISCOUNTS = "user_discounts"

    data class TableSpec(
        val name: String,
        val purpose: String,
        val columns: List<String>,
        val rlsRequired: Boolean = true
    ) {
        val columnsSummary: String get() = columns.joinToString(", ")
    }

    val TABLES: List<TableSpec> = listOf(
        TableSpec(
            name = TABLE_TEMPLATES,
            purpose = "Reel templates, pricing, slots, SEO & version blueprint",
            columns = listOf(
                "id", "version", "status", "title", "category", "mrp_inr",
                "selling_price_inr", "duration_sec", "fps", "aspect_ratios",
                "blueprint_json", "seo_metadata", "is_active", "updated_at"
            )
        ),
        TableSpec(
            name = TABLE_USER_PROFILES,
            purpose = "Customer profile metadata linked to auth.users",
            columns = listOf("id", "display_name", "email", "locale", "created_at", "updated_at")
        ),
        TableSpec(
            name = TABLE_WALLETS,
            purpose = "Per-user INR credit balance (owner read-only)",
            columns = listOf("user_id", "balance_inr", "currency", "updated_at")
        ),
        TableSpec(
            name = TABLE_REELS,
            purpose = "Generated customer reels & Supabase Storage output keys",
            columns = listOf("id", "user_id", "template_id", "status", "video_sec", "r2_output_key", "created_at")
        ),
        TableSpec(
            name = TABLE_AI_USAGE_LOGS,
            purpose = "Per-user & per-video token usage, cost & net profit ledger",
            columns = listOf(
                "id", "user_id", "reel_id", "template_id", "model",
                "input_tokens", "output_tokens", "video_sec",
                "actual_cost_inr", "user_paid_inr", "net_profit_inr", "created_at"
            )
        ),
        TableSpec(
            name = TABLE_PAYMENTS,
            purpose = "Payment orders, dynamic UPI QR expiry & webhook verification",
            columns = listOf(
                "id", "user_id", "order_id", "provider", "amount_inr",
                "credits", "qr_expires_at", "status", "webhook_verified", "created_at"
            )
        ),
        TableSpec(
            name = TABLE_USER_DISCOUNTS,
            purpose = "Account-only private discounts (strict owner SELECT-only RLS)",
            columns = listOf(
                "id", "user_id", "discount_type", "value", "message",
                "max_uses", "used_count", "expires_at", "is_active", "created_at"
            )
        ),
        TableSpec(
            name = TABLE_REGION_STATS,
            purpose = "Coarse country/state/city active user counts (no GPS)",
            columns = listOf("id", "country", "state", "city", "active_users", "updated_at")
        ),
        TableSpec(
            name = TABLE_APP_CONFIG,
            purpose = "Maintenance banner & Android version rollout flags",
            columns = listOf("key", "value", "updated_at")
        ),
        TableSpec(
            name = TABLE_ADMIN_AUDIT_LOGS,
            purpose = "Immutable admin mutation & security action trail",
            columns = listOf("id", "actor_id", "action_label", "detail", "created_at")
        )
    )

    data class SafeSqlTemplate(
        val id: String,
        val title: String,
        val badge: String,
        val sql: String
    )

    val SQL_TEMPLATES: List<SafeSqlTemplate> = listOf(
        SafeSqlTemplate(
            id = "create_schema",
            title = "Create Schema",
            badge = "SCHEMA",
            sql = """
-- Locked ReelCraft SchemaContract
CREATE TABLE IF NOT EXISTS public.$TABLE_TEMPLATES (
  id TEXT PRIMARY KEY,
  version TEXT NOT NULL DEFAULT 'v1.0',
  status TEXT NOT NULL DEFAULT 'draft',
  title TEXT NOT NULL,
  category TEXT NOT NULL,
  mrp_inr INTEGER NOT NULL DEFAULT 0,
  selling_price_inr INTEGER NOT NULL DEFAULT 0,
  duration_sec INTEGER NOT NULL DEFAULT 15,
  fps INTEGER NOT NULL DEFAULT 30,
  aspect_ratios TEXT[] NOT NULL DEFAULT ARRAY['9:16'],
  blueprint_json JSONB NOT NULL DEFAULT '{}'::jsonb,
  seo_metadata JSONB NOT NULL DEFAULT '{}'::jsonb,
  is_active BOOLEAN NOT NULL DEFAULT false,
  updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS public.$TABLE_USER_PROFILES (
  id UUID PRIMARY KEY REFERENCES auth.users(id) ON DELETE CASCADE,
  display_name TEXT,
  email TEXT,
  locale TEXT DEFAULT 'en-IN',
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS public.$TABLE_WALLETS (
  user_id UUID PRIMARY KEY REFERENCES auth.users(id) ON DELETE CASCADE,
  balance_inr NUMERIC(10,2) NOT NULL DEFAULT 0.00,
  currency TEXT NOT NULL DEFAULT 'INR',
  updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS public.$TABLE_REELS (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id UUID NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
  template_id TEXT NOT NULL REFERENCES public.$TABLE_TEMPLATES(id),
  status TEXT NOT NULL DEFAULT 'queued',
  video_sec NUMERIC(8,2) NOT NULL DEFAULT 0,
  r2_output_key TEXT,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS public.$TABLE_AI_USAGE_LOGS (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id UUID NOT NULL REFERENCES auth.users(id),
  reel_id UUID REFERENCES public.$TABLE_REELS(id),
  template_id TEXT REFERENCES public.$TABLE_TEMPLATES(id),
  model TEXT NOT NULL,
  input_tokens INTEGER NOT NULL DEFAULT 0,
  output_tokens INTEGER NOT NULL DEFAULT 0,
  video_sec NUMERIC(8,2) NOT NULL DEFAULT 0,
  actual_cost_inr NUMERIC(10,4) NOT NULL DEFAULT 0,
  user_paid_inr NUMERIC(10,2) NOT NULL DEFAULT 0,
  net_profit_inr NUMERIC(10,4) NOT NULL DEFAULT 0,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS public.$TABLE_PAYMENTS (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id UUID NOT NULL REFERENCES auth.users(id),
  order_id TEXT NOT NULL UNIQUE,
  provider TEXT NOT NULL,
  amount_inr NUMERIC(10,2) NOT NULL CHECK (amount_inr >= 0),
  credits INTEGER NOT NULL DEFAULT 0 CHECK (credits >= 0),
  qr_expires_at TIMESTAMPTZ,
  status TEXT NOT NULL DEFAULT 'pending' CHECK (status IN ('pending', 'captured', 'expired', 'failed')),
  webhook_verified BOOLEAN NOT NULL DEFAULT false,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS public.$TABLE_USER_DISCOUNTS (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id UUID NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
  discount_type TEXT NOT NULL CHECK (discount_type IN ('percent_off', 'flat_inr', 'bonus_credits')),
  value NUMERIC(10,2) NOT NULL CHECK (value > 0),
  message TEXT,
  max_uses INTEGER NOT NULL DEFAULT 1 CHECK (max_uses >= 1),
  used_count INTEGER NOT NULL DEFAULT 0 CHECK (used_count >= 0),
  expires_at TIMESTAMPTZ NOT NULL,
  is_active BOOLEAN NOT NULL DEFAULT true,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS public.$TABLE_REGION_STATS (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  country TEXT NOT NULL,
  state TEXT NOT NULL,
  city TEXT NOT NULL,
  active_users INTEGER NOT NULL DEFAULT 0 CHECK (active_users >= 0),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  UNIQUE (country, state, city)
);

CREATE TABLE IF NOT EXISTS public.$TABLE_APP_CONFIG (
  key TEXT PRIMARY KEY,
  value JSONB NOT NULL DEFAULT '{}'::jsonb,
  updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS public.$TABLE_ADMIN_AUDIT_LOGS (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  actor_id UUID REFERENCES auth.users(id),
  action_label TEXT NOT NULL,
  detail TEXT,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
            """.trimIndent()
        ),
        SafeSqlTemplate(
            id = "enable_strict_rls",
            title = "Enable Strict RLS",
            badge = "RLS ON",
            sql = """
-- Strict Owner-Only Row Level Security
ALTER TABLE public.$TABLE_TEMPLATES ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.$TABLE_USER_PROFILES ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.$TABLE_WALLETS ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.$TABLE_REELS ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.$TABLE_AI_USAGE_LOGS ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.$TABLE_PAYMENTS ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.$TABLE_USER_DISCOUNTS ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.$TABLE_REGION_STATS ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.$TABLE_APP_CONFIG ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.$TABLE_ADMIN_AUDIT_LOGS ENABLE ROW LEVEL SECURITY;

CREATE POLICY "templates_live_read" ON public.$TABLE_TEMPLATES
  FOR SELECT USING (is_active = true AND status = 'live');

CREATE POLICY "profiles_owner_rw" ON public.$TABLE_USER_PROFILES
  FOR ALL USING (auth.uid() = id) WITH CHECK (auth.uid() = id);

CREATE POLICY "wallets_owner_read" ON public.$TABLE_WALLETS
  FOR SELECT USING (auth.uid() = user_id);

CREATE POLICY "reels_owner_rw" ON public.$TABLE_REELS
  FOR ALL USING (auth.uid() = user_id) WITH CHECK (auth.uid() = user_id);

CREATE POLICY "usage_logs_owner_read" ON public.$TABLE_AI_USAGE_LOGS
  FOR SELECT USING (auth.uid() = user_id);

CREATE POLICY "payments_owner_read_only" ON public.$TABLE_PAYMENTS
  FOR SELECT USING (auth.uid() = user_id);

CREATE POLICY "user_discounts_owner_select_only" ON public.$TABLE_USER_DISCOUNTS
  FOR SELECT USING (auth.uid() = user_id AND is_active = true);

CREATE POLICY "region_stats_admin_read_only" ON public.$TABLE_REGION_STATS
  FOR SELECT USING ((auth.jwt() ->> 'role') = 'reelcraft_admin');

CREATE POLICY "app_config_public_read" ON public.$TABLE_APP_CONFIG
  FOR SELECT USING (key IN ('maintenance', 'android_rollout'));
            """.trimIndent()
        ),
        SafeSqlTemplate(
            id = "payments_rls",
            title = "Payments (Idempotency + RLS)",
            badge = "PAY",
            sql = """
-- Idempotent payments ledger (UNIQUE order_id) + owner-read-only RLS
CREATE TABLE IF NOT EXISTS public.$TABLE_PAYMENTS (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id UUID NOT NULL REFERENCES auth.users(id),
  order_id TEXT NOT NULL UNIQUE,
  provider TEXT NOT NULL,
  amount_inr NUMERIC(10,2) NOT NULL CHECK (amount_inr >= 0),
  credits INTEGER NOT NULL DEFAULT 0 CHECK (credits >= 0),
  qr_expires_at TIMESTAMPTZ,
  status TEXT NOT NULL DEFAULT 'pending' CHECK (status IN ('pending', 'captured', 'expired', 'failed')),
  webhook_verified BOOLEAN NOT NULL DEFAULT false,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_payments_user_created ON public.$TABLE_PAYMENTS (user_id, created_at DESC);
ALTER TABLE public.$TABLE_PAYMENTS ENABLE ROW LEVEL SECURITY;

-- Customers can ONLY read their own orders; writes happen exclusively via verified Backend Worker webhook
CREATE POLICY "payments_owner_read_only" ON public.$TABLE_PAYMENTS
  FOR SELECT USING (auth.uid() = user_id);
            """.trimIndent()
        ),
        SafeSqlTemplate(
            id = "user_discounts_rls",
            title = "User Discounts (Private RLS)",
            badge = "PRIVATE",
            sql = """
-- Account-only private discounts (strict auth.uid() = user_id SELECT-only RLS)
CREATE TABLE IF NOT EXISTS public.$TABLE_USER_DISCOUNTS (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id UUID NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
  discount_type TEXT NOT NULL CHECK (discount_type IN ('percent_off', 'flat_inr', 'bonus_credits')),
  value NUMERIC(10,2) NOT NULL CHECK (value > 0),
  message TEXT,
  max_uses INTEGER NOT NULL DEFAULT 1 CHECK (max_uses >= 1),
  used_count INTEGER NOT NULL DEFAULT 0 CHECK (used_count >= 0),
  expires_at TIMESTAMPTZ NOT NULL,
  is_active BOOLEAN NOT NULL DEFAULT true,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_user_discounts_owner ON public.$TABLE_USER_DISCOUNTS (user_id, is_active);
ALTER TABLE public.$TABLE_USER_DISCOUNTS ENABLE ROW LEVEL SECURITY;

-- Only the exact target account can ever read its private discount; mutations require Admin Worker role
CREATE POLICY "user_discounts_owner_select_only" ON public.$TABLE_USER_DISCOUNTS
  FOR SELECT USING (auth.uid() = user_id AND is_active = true);

CREATE POLICY "user_discounts_admin_manage" ON public.$TABLE_USER_DISCOUNTS
  FOR ALL USING ((auth.jwt() ->> 'role') = 'reelcraft_admin')
  WITH CHECK ((auth.jwt() ->> 'role') = 'reelcraft_admin');
            """.trimIndent()
        ),
        SafeSqlTemplate(
            id = "region_stats_rls",
            title = "Region Stats (Admin RLS)",
            badge = "GEO",
            sql = """
-- Coarse privacy-safe region analytics (from Worker IP headers, zero GPS)
CREATE TABLE IF NOT EXISTS public.$TABLE_REGION_STATS (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  country TEXT NOT NULL,
  state TEXT NOT NULL,
  city TEXT NOT NULL,
  active_users INTEGER NOT NULL DEFAULT 0 CHECK (active_users >= 0),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  UNIQUE (country, state, city)
);

ALTER TABLE public.$TABLE_REGION_STATS ENABLE ROW LEVEL SECURITY;

-- Admin-read-only RLS; customer accounts cannot query aggregate regional counts
CREATE POLICY "region_stats_admin_read_only" ON public.$TABLE_REGION_STATS
  FOR SELECT USING ((auth.jwt() ->> 'role') = 'reelcraft_admin');
            """.trimIndent()
        ),
        SafeSqlTemplate(
            id = "admin_role_guard",
            title = "Admin Role Guard",
            badge = "GUARD",
            sql = """
-- Admin-only policy for audit logs and mutations
CREATE POLICY "audit_logs_admin_only" ON public.$TABLE_ADMIN_AUDIT_LOGS
  FOR SELECT USING ((auth.jwt() ->> 'role') = 'reelcraft_admin');

CREATE OR REPLACE FUNCTION public.log_admin_template_mutation()
RETURNS TRIGGER AS $$
BEGIN
  INSERT INTO public.$TABLE_ADMIN_AUDIT_LOGS (actor_id, action_label, detail)
  VALUES (auth.uid(), TG_OP || ' ' || '$TABLE_TEMPLATES', NEW.id || ' (' || NEW.version || ')');
  RETURN NEW;
END;
$$ LANGUAGE plpgsql SECURITY DEFINER;

DROP TRIGGER IF EXISTS trg_templates_admin_audit ON public.$TABLE_TEMPLATES;
CREATE TRIGGER trg_templates_admin_audit
  AFTER INSERT OR UPDATE ON public.$TABLE_TEMPLATES
  FOR EACH ROW EXECUTE FUNCTION public.log_admin_template_mutation();
            """.trimIndent()
        )
    )
}
