package org.jenkinsci.plugins.gravatar.model;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class AvatarUrlTemplateTest {

    /** MD5 of "myemailaddress@example.com", the example in the Gravatar documentation. */
    private static final String HASH = "0bc83cb571cd1c50ba6f3e8a78ef1346";

    @Test
    void itFillsInAllPlaceholders() {
        var template = AvatarUrlTemplate.parse("https://avatars.example.com/{md5}/{email}/{userid}?s={size}");
        assertThat(
                template.expand(" MyEmailAddress@example.com ", "alice", 48),
                is("https://avatars.example.com/" + HASH + "/MyEmailAddress%40example.com/alice?s=48"));
    }

    @Test
    void itEncodesTheEmailAddressAndUserId() {
        var template = AvatarUrlTemplate.parse("https://avatars.example.com/{email}/{userid}");
        assertThat(
                template.expand("jane+ci@example.com", "jane doe/x", 48),
                is("https://avatars.example.com/jane%2Bci%40example.com/jane%20doe%2Fx"));
    }

    @Test
    void itUsesAnEmptyUserIdWhenItIsUnknown() {
        var template = AvatarUrlTemplate.parse("https://avatars.example.com/{userid}.png");
        assertThat(template.expand("jane@example.com", null, 48), is("https://avatars.example.com/.png"));
    }

    @Test
    void itKeepsTextThatLooksLikeAReplacementLiterally() {
        var template = AvatarUrlTemplate.parse("https://avatars.example.com/a$1\\b/{size}");
        assertThat(template.expand("jane@example.com", "jane", 16), is("https://avatars.example.com/a$1\\b/16"));
    }

    @Test
    void itDoesNotAcceptNonPositiveSizes() {
        var template = AvatarUrlTemplate.parse("https://avatars.example.com/{md5}");
        assertThrows(IllegalArgumentException.class, () -> template.expand("jane@example.com", "jane", 0));
    }

    @Test
    void itReturnsTheOriginForTheContentSecurityPolicy() {
        assertThat(
                AvatarUrlTemplate.parse("HTTPS://avatars.example.com:8443/a/{md5}?s={size}")
                        .getOrigin(),
                is("https://avatars.example.com:8443"));
        assertThat(
                AvatarUrlTemplate.parse("http://avatars.example.com?u={userid}").getOrigin(),
                is("http://avatars.example.com"));
    }

    @Test
    void itTrimsTheTemplate() {
        assertThat(
                AvatarUrlTemplate.parse("  https://avatars.example.com/{md5}  ").toString(),
                is("https://avatars.example.com/{md5}"));
    }

    @Test
    void itAcceptsValidTemplates() {
        assertThat(AvatarUrlTemplate.check("https://avatars.example.com/{md5}?s={size}"), is(nullValue()));
        assertThat(AvatarUrlTemplate.check("http://localhost:8080/avatars/{userid}"), is(nullValue()));
        assertThat(AvatarUrlTemplate.check("https://avatars.example.com/same.png"), is(nullValue()));
    }

    @Test
    void itRejectsTemplatesWithoutHttpOrHttps() {
        assertThat(AvatarUrlTemplate.check(""), containsString("empty"));
        assertThat(AvatarUrlTemplate.check("avatars.example.com/{md5}"), containsString("http://"));
        assertThat(AvatarUrlTemplate.check("ftp://avatars.example.com/{md5}"), containsString("http://"));
        assertThat(AvatarUrlTemplate.check("javascript:alert(1)"), containsString("http://"));
        assertThat(AvatarUrlTemplate.check("https:///{md5}"), containsString("http://"));
    }

    @Test
    void itRejectsPlaceholdersInTheHostName() {
        assertThat(AvatarUrlTemplate.check("https://{userid}.example.com/a.png"), containsString("host name"));
    }

    @Test
    void itRejectsUnknownPlaceholders() {
        assertThat(
                AvatarUrlTemplate.check("https://avatars.example.com/{usermd5email}"),
                containsString("{usermd5email}"));
    }

    @Test
    void parseRejectsInvalidTemplates() {
        assertThrows(IllegalArgumentException.class, () -> AvatarUrlTemplate.parse("ftp://avatars.example.com/{md5}"));
    }

    @Test
    void itKnowsWhetherAllUsersGetTheSameImage() {
        assertThat(
                AvatarUrlTemplate.parse("https://avatars.example.com/same.png").isConstant(), is(true));
        assertThat(AvatarUrlTemplate.parse("https://avatars.example.com/{md5}").isConstant(), is(false));
    }
}
