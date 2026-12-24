package ui;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordUtilTest {

    private static final String SALT = "AAECAwQFBgcICQoLDA0ODw==";
    private static final String OTHER_SALT = "Dw4NDAsKCQgHBgUEAwIBAA==";

    @Test
    void acceptsOnlyTheMatchingPassword() throws Exception {
        String hash = PasswordUtil.hashPassword("correct horse", SALT);

        assertTrue(PasswordUtil.passwordMatches("correct horse", SALT, hash));
        assertFalse(PasswordUtil.passwordMatches("Correct horse", SALT, hash));
        assertFalse(PasswordUtil.passwordMatches("", SALT, hash));
    }

    @Test
    void samePasswordWithAnotherSaltHasAnotherHash() throws Exception {
        assertNotEquals(PasswordUtil.hashPassword("secret", SALT), PasswordUtil.hashPassword("secret", OTHER_SALT));
    }

    @Test
    void rejectsMissingOrDamagedStoredValues() {
        assertFalse(PasswordUtil.passwordMatches(null, SALT, "hash"));
        assertFalse(PasswordUtil.passwordMatches("secret", null, "hash"));
        assertFalse(PasswordUtil.passwordMatches("secret", SALT, null));
        assertFalse(PasswordUtil.passwordMatches("secret", "not base64!", "hash"));
    }
}
