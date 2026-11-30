package org.jenkinsci.plugins.gravatar.model;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.jenkinsci.plugins.gravatar.model.Gravatar.DefaultImage;
import org.junit.jupiter.api.Test;

class GravatarTest {

    private static final String HASH = "0bc83cb571cd1c50ba6f3e8a78ef1346";

    @Test
    void hashesTheTrimmedLowerCaseEmail() {
        assertThat(
                new Gravatar().getUrl(" MyEmailAddress@example.com "),
                is("http://www.gravatar.com/avatar/" + HASH + ".jpg"));
    }

    @Test
    void usesTheSecureHostForHttps() {
        assertThat(
                new Gravatar().setHttps(true).getUrl("myemailaddress@example.com"),
                is("https://secure.gravatar.com/avatar/" + HASH + ".jpg"));
    }

    @Test
    void addsSizeAndDefaultImageParameters() {
        assertThat(
                new Gravatar()
                        .setHttps(true)
                        .setSize(48)
                        .setDefaultImage(DefaultImage.MYSTERY_MAN)
                        .getUrl("myemailaddress@example.com"),
                is("https://secure.gravatar.com/avatar/" + HASH + ".jpg?s=48&d=mm"));
    }

    @Test
    void leavesOutTheDefaultSize() {
        assertThat(
                new Gravatar()
                        .setSize(Gravatar.DEFAULT_SIZE)
                        .setDefaultImage(DefaultImage.HTTP_404)
                        .getUrl("myemailaddress@example.com"),
                is("http://www.gravatar.com/avatar/" + HASH + ".jpg?d=404"));
    }

    @Test
    void rejectsNullEmail() {
        assertThrows(IllegalArgumentException.class, () -> new Gravatar().getUrl(null));
    }

    @Test
    void rejectsOutOfRangeSizes() {
        assertThrows(IllegalArgumentException.class, () -> new Gravatar().setSize(0));
        assertThrows(IllegalArgumentException.class, () -> new Gravatar().setSize(Gravatar.MAX_SIZE + 1));
    }
}
