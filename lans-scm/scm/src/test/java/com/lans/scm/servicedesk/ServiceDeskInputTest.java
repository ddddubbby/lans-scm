package com.lans.scm.servicedesk;

import org.junit.jupiter.api.Test;

import java.util.Base64;
import java.util.Collections;
import java.util.List;
import java.util.OptionalLong;

import static org.junit.jupiter.api.Assertions.*;

class ServiceDeskInputTest {

    @Test
    void serialNormalizerFoldsWidthSpacesAndCase() {
        assertEquals("SN240655", ServiceSerialNormalizer.normalize("sn240655"));
        assertEquals("SN240655", ServiceSerialNormalizer.normalize("ＳＮ２４０６５５"));
        assertEquals("SN240655", ServiceSerialNormalizer.normalize("  sn 24\t06\n55 "));
        assertEquals("SN240655", ServiceSerialNormalizer.normalize("ｓｎ　2406\u00A055"));
        assertEquals("BR-01/A", ServiceSerialNormalizer.normalize("ｂr－01／a"));
        assertEquals("电子秤01", ServiceSerialNormalizer.normalize("电子秤 01"));
        assertEquals("", ServiceSerialNormalizer.normalize(" \u3000 "));
        assertEquals("", ServiceSerialNormalizer.normalize(null));
    }

    @Test
    void orderCodeRoundTrips() {
        assertEquals("FW00001010", ServiceOrderCode.format(1010L));
        assertEquals(OptionalLong.of(1010), ServiceOrderCode.parseId("FW00001010"));
        assertEquals(OptionalLong.of(1010), ServiceOrderCode.parseId(" fw00001010 "));
        assertEquals(OptionalLong.of(1010), ServiceOrderCode.parseId("1010"));
        assertEquals(OptionalLong.empty(), ServiceOrderCode.parseId("FW"));
        assertEquals(OptionalLong.empty(), ServiceOrderCode.parseId("XS123"));
        assertEquals(OptionalLong.empty(), ServiceOrderCode.parseId("1010 or 1=1"));
    }

    private static byte[] withMagic(int size, int... magic) {
        byte[] bytes = new byte[size];
        for (int i = 0; i < magic.length; i++) {
            bytes[i] = (byte) magic[i];
        }
        return bytes;
    }

    private static byte[] jpeg(int size) {
        return withMagic(size, 0xFF, 0xD8, 0xFF);
    }

    private static byte[] png(int size) {
        return withMagic(size, 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n');
    }

    private static String base64(byte[] bytes) {
        return Base64.getEncoder().encodeToString(bytes);
    }

    @Test
    void acceptsJpegAndPngAndRewritesThePrefixFromContent() {
        List<String> result = ServiceImageValidator.validate(List.of(
                base64(jpeg(16)),
                "data:image/jpeg;base64," + base64(png(16))));
        assertEquals("data:image/jpeg;base64," + base64(jpeg(16)), result.get(0));
        assertEquals("data:image/png;base64," + base64(png(16)), result.get(1));
        assertEquals(List.of(), ServiceImageValidator.validate(null));
    }

    @Test
    void rejectsForgedExtensionsAndGarbage() {
        String gif = "data:image/png;base64," + base64("GIF89a-not-a-png".getBytes());
        String truncatedPng = "data:image/png;base64," + base64(new byte[]{(byte) 0x89, 'P', 'N', 'G'});
        for (String bad : new String[]{gif, truncatedPng, "data:text/html;base64,PGh0bWw+", "!!!", "", "  "}) {
            assertThrows(ServiceDomainException.class, () -> ServiceImageValidator.validate(List.of(bad)), bad);
        }
        assertThrows(ServiceDomainException.class,
                () -> ServiceImageValidator.validate(Collections.singletonList(null)));
    }

    @Test
    void enforcesSizeAndCountLimits() {
        assertEquals(1, ServiceImageValidator.validate(List.of(base64(jpeg(512000)))).size());
        assertThrows(ServiceDomainException.class,
                () -> ServiceImageValidator.validate(List.of(base64(jpeg(512001)))));
        assertThrows(ServiceDomainException.class,
                () -> ServiceImageValidator.validate(List.of(base64(jpeg(900000)))));
        String one = base64(jpeg(8));
        assertEquals(6, ServiceImageValidator.validate(Collections.nCopies(6, one)).size());
        assertThrows(ServiceDomainException.class,
                () -> ServiceImageValidator.validate(Collections.nCopies(7, one)));
    }
}
