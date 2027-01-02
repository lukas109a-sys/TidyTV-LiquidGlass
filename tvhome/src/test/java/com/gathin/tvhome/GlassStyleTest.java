package com.gathin.tvhome;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

/** glass_style from config.xml or a theme: rim or halo by name, glass for anything else. */
public class GlassStyleTest {

    @Test
    public void rimByNameAnyCase() {
        assertEquals(Config.GLASS_RIM, Config.glassStyle("rim"));
        assertEquals(Config.GLASS_RIM, Config.glassStyle(" Rim "));
    }

    @Test
    public void haloByNameAnyCase() {
        assertEquals(Config.GLASS_HALO, Config.glassStyle("halo"));
        assertEquals(Config.GLASS_HALO, Config.glassStyle("HALO "));
    }

    @Test
    public void liquidByNameAnyCase() {
        assertEquals(Config.GLASS_LIQUID, Config.glassStyle("liquid"));
        assertEquals(Config.GLASS_LIQUID, Config.glassStyle(" Liquid-Glass "));
    }

    @Test
    public void novaStylesByNameAnyCase() {
        assertEquals(Config.GLASS_NOVA1, Config.glassStyle("nova1"));
        assertEquals(Config.GLASS_NOVA1, Config.glassStyle(" Nova-1 "));
        assertEquals(Config.GLASS_NOVA2, Config.glassStyle("nova2"));
        assertEquals(Config.GLASS_NOVA2, Config.glassStyle(" NOVA-2 "));
    }

    @Test
    public void anythingElseIsGlass() {
        assertEquals(Config.GLASS_DEFAULT, Config.glassStyle("glass"));
        assertEquals(Config.GLASS_DEFAULT, Config.glassStyle(""));
        assertEquals(Config.GLASS_DEFAULT, Config.glassStyle(null));
        assertEquals(Config.GLASS_DEFAULT, Config.glassStyle("frosted"));
    }
}
