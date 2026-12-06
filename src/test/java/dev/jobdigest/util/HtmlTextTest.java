package dev.jobdigest.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HtmlTextTest {

    @Test
    void convertsBasicMarkupAndEntitiesToReadableText() {
        assertEquals("Engineer & team lead", HtmlText.plainText("<b>Engineer</b> &amp; team lead"));
    }

    @Test
    void capsVeryLongDescriptions() {
        String text = "x".repeat(5000);

        assertEquals(4000, HtmlText.plainText(text).length());
        assertTrue(HtmlText.plainText(text).startsWith("x"));
    }
}