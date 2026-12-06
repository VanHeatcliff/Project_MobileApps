-- =====================================================================
--  Aktifkan Row Level Security (RLS) di tabel operasional Back End
--  supaya data user tidak dapat dibaca lewat anon/public key Supabase.
-- =====================================================================

ALTER TABLE IF EXISTS users ENABLE ROW LEVEL SECURITY;
ALTER TABLE IF EXISTS refresh_tokens ENABLE ROW LEVEL SECURITY;
ALTER TABLE IF EXISTS user_selected_plants ENABLE ROW LEVEL SECURITY;
ALTER TABLE IF EXISTS garden_profiles ENABLE ROW LEVEL SECURITY;
ALTER TABLE IF EXISTS ai_quotas ENABLE ROW LEVEL SECURITY;
ALTER TABLE IF EXISTS garden_designs ENABLE ROW LEVEL SECURITY;
ALTER TABLE IF EXISTS garden_design_plants ENABLE ROW LEVEL SECURITY;
ALTER TABLE IF EXISTS partner_leads ENABLE ROW LEVEL SECURITY;
