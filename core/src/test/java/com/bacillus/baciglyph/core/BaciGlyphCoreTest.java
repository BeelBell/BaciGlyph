package com.bacillus.baciglyph.core;

import com.bacillus.baciglyph.core.config.BaciGlyphConfig;
import com.bacillus.baciglyph.core.font.FontJsonGenerator;
import com.bacillus.baciglyph.core.font.FontValidator;
import com.bacillus.baciglyph.core.google.GoogleFontUrlParser;
import com.bacillus.baciglyph.core.google.GoogleFontsImporter;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BaciGlyphCoreTest {

    @Test
    void parsesGoogleFontsSpecimenUrl() {
        GoogleFontUrlParser.ParsedRequest req =
                GoogleFontUrlParser.parse("https://fonts.google.com/specimen/IBM+Plex+Sans+Thai?query=thai");
        assertEquals("IBM Plex Sans Thai", req.getFamilyName());
        assertFalse(req.isDirectFontFile());
        assertEquals("https://fonts.googleapis.com/css2?family=IBM+Plex+Sans+Thai", req.getRequestUrl());
    }

    @Test
    void parsesGoogleFontsCss2Url() {
        GoogleFontUrlParser.ParsedRequest req =
                GoogleFontUrlParser.parse("https://fonts.googleapis.com/css2?family=Prompt:wght@400;700&display=swap");
        assertEquals("Prompt", req.getFamilyName());
        assertFalse(req.isDirectFontFile());
        assertEquals("https://fonts.googleapis.com/css2?family=Prompt", req.getRequestUrl());
    }

    @Test
    void parsesPlainFamilyName() {
        GoogleFontUrlParser.ParsedRequest req = GoogleFontUrlParser.parse("Kanit");
        assertEquals("Kanit", req.getFamilyName());
        assertEquals("https://fonts.googleapis.com/css2?family=Kanit", req.getRequestUrl());
    }

    @Test
    void rejectsNonGoogleHosts() {
        assertThrows(IllegalArgumentException.class,
                () -> GoogleFontUrlParser.parse("https://evil.example.com/font.ttf"));
    }

    @Test
    void extractsThaiSubsetFromCss() {
        String css = "/* latin */\n"
                + "@font-face { src: url(https://fonts.gstatic.com/s/prompt/latin.ttf) format('truetype'); }\n"
                + "/* thai */\n"
                + "@font-face { src: url(https://fonts.gstatic.com/s/prompt/thai.ttf) format('truetype'); }\n";
        assertEquals("https://fonts.gstatic.com/s/prompt/thai.ttf",
                GoogleFontsImporter.extractFontUrlFromCss(css));
    }

    @Test
    void validatesFontHeadersAndFileNames() {
        assertTrue(FontValidator.isValidFontHeader(new byte[]{0x00, 0x01, 0x00, 0x00}));
        assertTrue(FontValidator.isValidFontHeader(new byte[]{'O', 'T', 'T', 'O'}));
        assertFalse(FontValidator.isValidFontHeader(new byte[]{'P', 'K', 0x03, 0x04}));
        assertEquals("IBM_Plex_Sans_Thai.ttf",
                FontValidator.sanitizeFileName("IBM Plex Sans Thai", ".ttf"));
    }

    @Test
    void generatesDefaultFontJson() {
        BaciGlyphConfig cfg = new BaciGlyphConfig();
        String enabledJson = FontJsonGenerator.generateDefaultFontJson(cfg, true);
        assertTrue(enabledJson.contains("\"type\": \"ttf\""));
        assertTrue(enabledJson.contains("\"file\": \"baciglyph:active_font.ttf\""));
        assertTrue(enabledJson.contains("\"skip\""));

        cfg.setEnabled(false);
        String disabledJson = FontJsonGenerator.generateDefaultFontJson(cfg, true);
        assertTrue(disabledJson.contains("\"providers\": []"));
    }
}
