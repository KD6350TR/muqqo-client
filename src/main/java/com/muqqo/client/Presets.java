package com.muqqo.client;

import java.util.ArrayList;
import java.util.List;

// Ready-made color themes (HUD and menu together) plus the ones the player saved
final class Presets {
    record Preset(String name, int text, int background, int accent, int saturation, int gui, int preview,
                  int menuAccent, int menuAccent2, int menuText, boolean saved) {}

    // name | accent | second accent | dark base tone
    private static final String[] TABLE = {
            "Mor Dalga|8B5CF6|22D3EE|101018", "Okyanus|38BDF8|22D3EE|0B1E33", "Neon Pembe|FF2BD6|39FF14|1A0524",
            "Gül|FB7185|FDBA74|2A1020", "Gün Batımı|FB923C|F43F5E|1F0F14", "Orman|22C55E|A3E635|0B1A10",
            "Lav|EF4444|F97316|1A0B0B", "Buz|7DD3FC|E0F2FE|0B1622", "Sakura|F9A8D4|FBCFE8|1F1018",
            "Siber Punk|FDE047|F0ABFC|140A24", "Matrix|22FF66|00CC44|020A04", "Çöl|FBBF24|D97706|1C140A",
            "Nane|5EEAD4|2DD4BF|08181A", "Gece Mavisi|6366F1|3B82F6|0A0C1E", "Kızıl Ay|DC2626|7F1D1D|140808",
            "Altın|FACC15|CA8A04|171204", "Gümüş|CBD5E1|94A3B8|0F1218", "Zümrüt|10B981|34D399|06150F",
            "Safir|2563EB|60A5FA|08122A", "Yakut|E11D48|FB7185|1A0710", "Ametist|A855F7|D8B4FE|150A24",
            "Turkuaz|14B8A6|06B6D4|061718", "Mercan|FB7185|FDA4AF|241012", "Limon|BEF264|FDE047|12160A",
            "Gece Yarısı|4F46E5|7C3AED|07071A", "Aurora|34D399|818CF8|0A1420", "Şeftali|FDBA74|FCA5A5|201410",
            "Lavanta|C4B5FD|A5B4FC|120F1E", "Kobalt|1D4ED8|38BDF8|060D24", "Krom|E5E7EB|9CA3AF|111111",
            "Kan|EF4444|991B1B|0F0505", "Kızıl Orman|16A34A|DC2626|0A140A", "Pembe Rüya|F472B6|A78BFA|1A0E1E",
            "Elektrik|3B82F6|A3E635|060A18", "Güneş|FDE047|FB923C|1A1406", "Dolunay|E2E8F0|818CF8|0C0E18",
            "Kuzey Işıkları|4ADE80|22D3EE|07141A", "Ateş|F97316|FACC15|1A0C04", "Deniz Köpüğü|99F6E4|67E8F9|0A1A1C",
            "Kiraz|BE123C|F9A8D4|180810", "Zeytin|84CC16|CA8A04|10140A", "Gökyüzü|0EA5E9|BAE6FD|0A1620",
            "Mor Duman|9333EA|6D28D9|0E0618", "Karamel|D97706|92400E|1A1008", "Şeker|FF6AD5|C795FF|1A0A20",
            "Neon Yeşil|39FF14|CCFF00|050F05", "Neon Mavi|00F0FF|0066FF|030A18", "Neon Turuncu|FF7A00|FFB800|180A02",
            "Retro Dalga|FF71CE|01CDFE|0B0220", "Vapor|B967FF|05FFA1|10042A", "Synthwave|FF00A0|00E5FF|120428",
            "Siber Limon|DFFF00|00FFC8|0A1004", "Bakır|B45309|F59E0B|1A0E06", "Pas|C2410C|78350F|140A06",
            "Kum|FDE68A|D6D3D1|1A170F", "Bulut|E0F2FE|C7D2FE|10141C", "Gece Kuşu|8B5CF6|EC4899|0F0A1E",
            "Böğürtlen|7E22CE|BE185D|14061A", "Çilek|F43F5E|FB7185|1E0A10", "Mango|FBBF24|F97316|1C1206",
            "Nar|9F1239|E11D48|14060C", "Yosun|65A30D|15803D|0A1206", "Çam|166534|4ADE80|06120A",
            "Derin Okyanus|0369A1|0891B2|04101A", "Mavi Göl|38BDF8|818CF8|0A1226", "Granit|94A3B8|64748B|0E1116",
            "Kömür|F97316|71717A|0C0C0C", "Gece Yeşili|059669|0D9488|04120E", "Lav Lambası|F97316|D946EF|160820",
            "Elektrik Mor|7C3AED|06B6D4|0B0620", "Hardal|CA8A04|EAB308|161204", "Menekşe|8B5CF6|C084FC|120A1C",
            "Gül Kurusu|D4A5A5|BE8B8B|1C1212", "Şafak|FB7185|FBBF24|1C0E12", "Mistik|818CF8|F0ABFC|0E0A1C",
            "Işık Yılı|67E8F9|C4B5FD|060C18", "Paslı Mavi|38BDF8|B45309|0A1018", "Taş Mavisi|60A5FA|94A3B8|0C1220",
            "Mürdüm|6B21A8|DB2777|12061A", "Fındık|A16207|78716C|18130A", "Kakao|92400E|D6A56B|140C06",
            "Sütlü Kahve|D6B58C|A8806B|18120C", "Kırmızı Elma|EF4444|84CC16|160A08", "Yeşil Elma|84CC16|FDE047|0E1406",
            "Kayısı|FB923C|FCD34D|1C1006", "Erik|7E22CE|F472B6|12061A", "Kiraz Çiçeği|FBCFE8|F9A8D4|1E1218",
            "Pastel Mavi|A5D8FF|C4B5FD|10141C", "Pastel Yeşil|A7F3D0|BEF264|0C1814", "Pastel Sarı|FEF08A|FED7AA|1A180C",
            "Monokrom|FFFFFF|A1A1AA|0A0A0A", "Karanlık Mod|71717A|52525A|050505", "Ay Işığı|E0E7FF|A5B4FC|0A0C14",
            "Mavi Neon Gece|3B82F6|E879F9|070914", "Zehir|A3E635|A21CAF|0C1004", "Buzul|67E8F9|FFFFFF|081418",
            "Volkan|EF4444|FACC15|140606", "Orkide|D946EF|F0ABFC|160A1A", "Derin Uzay|6366F1|22D3EE|03030F",
            "Gökkuşağı|FF5555|55FFFF|101018"
    };

    private static final List<Preset> BUILT_IN = buildAll();

    private static List<Preset> buildAll() {
        List<Preset> list = new ArrayList<>();
        for (String row : TABLE) {
            String[] p = row.split("\\|");
            int accent = 0xFF000000 | Integer.parseInt(p[1], 16);
            int accent2 = 0xFF000000 | Integer.parseInt(p[2], 16);
            int base = Integer.parseInt(p[3], 16);
            int preview = 0xC0000000 | (SettingsScreen.lerp(base, accent & 0xFFFFFF, 0.14f) & 0xFFFFFF);
            list.add(new Preset(p[0], 0xFFFFFFFF, 0xA0000000 | base, accent, accent2, 0xE0000000 | base, preview,
                    accent, accent2, 0xFFE6E8F0, false));
        }
        return list;
    }

    // Saved presets come first
    static List<Preset> all() {
        List<Preset> list = new ArrayList<>();
        for (Config.SavedPreset s : Config.INSTANCE.savedPresets) {
            list.add(new Preset(s.name, s.text, s.background, s.accent, s.saturation, s.gui, s.preview,
                    s.menuAccent, s.menuAccent2, s.menuText, true));
        }
        list.addAll(BUILT_IN);
        return list;
    }

    static void apply(Preset p) {
        Config c = Config.INSTANCE;
        c.textColor = p.text();
        c.backgroundColor = p.background();
        c.accentColor = p.accent();
        c.saturationColor = p.saturation();
        c.guiColor = p.gui();
        c.previewColor = p.preview();
        c.menuAccent = p.menuAccent();
        c.menuAccent2 = p.menuAccent2();
        c.menuText = p.menuText();
        Config.save();
    }

    // Saves the colors that are active right now under a name; an existing preset with that name is replaced
    static void saveCurrent(String name) {
        Config c = Config.INSTANCE;
        Config.SavedPreset s = new Config.SavedPreset();
        s.name = name;
        s.text = c.textColor;
        s.background = c.backgroundColor;
        s.accent = c.accentColor;
        s.saturation = c.saturationColor;
        s.gui = c.guiColor;
        s.preview = c.previewColor;
        s.menuAccent = c.menuAccent;
        s.menuAccent2 = c.menuAccent2;
        s.menuText = c.menuText;
        c.savedPresets.removeIf(old -> name.equals(old.name));
        c.savedPresets.add(0, s);
        Config.save();
    }

    static void delete(String name) {
        Config.INSTANCE.savedPresets.removeIf(old -> name.equals(old.name));
        Config.save();
    }
}
