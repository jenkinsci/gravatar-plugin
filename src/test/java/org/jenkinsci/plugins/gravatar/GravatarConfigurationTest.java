package org.jenkinsci.plugins.gravatar;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertThrows;

import hudson.model.User;
import hudson.tasks.Mailer;
import hudson.util.FormValidation;
import java.time.Duration;
import java.time.Instant;
import org.htmlunit.FailingHttpStatusCodeException;
import org.jenkinsci.plugins.gravatar.cache.GravatarImageResolutionCacheInstance;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jvnet.hudson.test.JenkinsRule;
import org.jvnet.hudson.test.junit.jupiter.WithJenkins;

@WithJenkins
class GravatarConfigurationTest {

    private static final String EMAIL = "MyEmailAddress@example.com";

    /** MD5 of "myemailaddress@example.com", the example in the Gravatar documentation. */
    private static final String HASH = "0bc83cb571cd1c50ba6f3e8a78ef1346";

    private JenkinsRule j;

    @BeforeEach
    void setUp(JenkinsRule j) {
        this.j = j;
        GravatarImageResolutionCacheInstance.INSTANCE.invalidateAll();
    }

    @Test
    void templateIsEmptyByDefault() {
        assertThat(GravatarConfiguration.get().getAvatarUrlTemplate(), is(nullValue()));
        assertThat(GravatarConfiguration.currentTemplate(), is(nullValue()));
    }

    @Test
    void templateSurvivesAConfigurationRoundtrip() throws Exception {
        GravatarConfiguration.get().setAvatarUrlTemplate("https://avatars.example.com/{md5}?s={size}");
        j.configRoundtrip();
        assertThat(
                GravatarConfiguration.get().getAvatarUrlTemplate(), is("https://avatars.example.com/{md5}?s={size}"));
    }

    @Test
    void emptyTemplateMeansGravatar() {
        var configuration = GravatarConfiguration.get();
        configuration.setAvatarUrlTemplate("https://avatars.example.com/{md5}");
        configuration.setAvatarUrlTemplate("   ");
        assertThat(configuration.getAvatarUrlTemplate(), is(nullValue()));
        assertThat(GravatarConfiguration.currentTemplate(), is(nullValue()));
    }

    @Test
    void invalidTemplateIsRejected() {
        var configuration = GravatarConfiguration.get();
        assertThrows(
                IllegalArgumentException.class,
                () -> configuration.setAvatarUrlTemplate("ftp://avatars.example.com/{md5}"));
        assertThat(configuration.getAvatarUrlTemplate(), is(nullValue()));
    }

    @Test
    void invalidTemplateIsRejectedByTheForm() throws Exception {
        var webClient = j.createWebClient();
        var form = webClient.goTo("configure").getFormByName("config");
        form.getInputByName("_.avatarUrlTemplate").setValue("https://avatars.example.com/{usermd5email}");
        var e = assertThrows(FailingHttpStatusCodeException.class, () -> j.submit(form));
        assertThat(e.getStatusCode(), is(400));
        assertThat(GravatarConfiguration.get().getAvatarUrlTemplate(), is(nullValue()));
    }

    @Test
    void formValidation() {
        var configuration = GravatarConfiguration.get();
        assertThat(configuration.doCheckAvatarUrlTemplate("").kind, is(FormValidation.Kind.OK));
        assertThat(
                configuration.doCheckAvatarUrlTemplate("https://avatars.example.com/{md5}").kind,
                is(FormValidation.Kind.OK));
        assertThat(
                configuration.doCheckAvatarUrlTemplate("https://avatars.example.com/same.png").kind,
                is(FormValidation.Kind.WARNING));
        assertThat(
                configuration.doCheckAvatarUrlTemplate("https://avatars.example.com/{usermd5email}").kind,
                is(FormValidation.Kind.ERROR));
    }

    @Test
    void templateServerIsAllowedByTheContentSecurityPolicy() throws Exception {
        GravatarConfiguration.get().setAvatarUrlTemplate("https://avatars.example.com:8443/{md5}");
        var response = j.createWebClient().goTo("").getWebResponse();
        String policy = response.getResponseHeaderValue("Content-Security-Policy-Report-Only");
        if (policy == null) {
            policy = response.getResponseHeaderValue("Content-Security-Policy");
        }
        assertThat(policy, containsString("https://avatars.example.com:8443"));
    }

    @Test
    void imageFromTheTemplateIsUsedWhenItExists() throws Exception {
        // Jenkins itself serves robots.txt, so the HEAD request for the image succeeds.
        GravatarConfiguration.get().setAvatarUrlTemplate(j.getURL() + "robots.txt?user={userid}&hash={md5}&s={size}");
        var user = userWithEmail("template-user");

        assertThat(avatarOf(user), is(j.getURL() + "robots.txt?user=template-user&hash=" + HASH + "&s=48"));
    }

    @Test
    void defaultImageIsUsedWhenTheTemplateServerHasNoImage() throws Exception {
        GravatarConfiguration.get().setAvatarUrlTemplate(j.getURL() + "no-such-avatar/{md5}");
        var user = userWithEmail("template-user-without-image");

        GravatarImageResolutionCacheInstance.INSTANCE.loadIfUnknown(user);
        assertThat(new UserGravatarResolver().findAvatarFor(user, 48, 48), is(nullValue()));
    }

    @Test
    void changingTheTemplateLooksUpImagesAgain() throws Exception {
        GravatarConfiguration.get().setAvatarUrlTemplate(j.getURL() + "robots.txt?hash={md5}");
        var user = userWithEmail("template-user-changed");
        assertThat(avatarOf(user), is(j.getURL() + "robots.txt?hash=" + HASH));

        GravatarConfiguration.get().setAvatarUrlTemplate(j.getURL() + "no-such-avatar/{md5}");
        Instant deadline = Instant.now().plus(Duration.ofSeconds(30));
        while (new UserGravatarResolver().findAvatarFor(user, 48, 48) != null) {
            if (Instant.now().isAfter(deadline)) {
                throw new AssertionError("The image of the previous server is still used");
            }
            Thread.sleep(100);
        }
    }

    private User userWithEmail(String id) throws Exception {
        var user = User.getById(id, true);
        user.addProperty(new Mailer.UserProperty(EMAIL));
        return user;
    }

    private String avatarOf(User user) throws InterruptedException {
        Instant deadline = Instant.now().plus(Duration.ofSeconds(30));
        GravatarImageResolutionCacheInstance.INSTANCE.loadIfUnknown(user);
        String url;
        while ((url = new UserGravatarResolver().findAvatarFor(user, 48, 48)) == null
                && Instant.now().isBefore(deadline)) {
            Thread.sleep(100);
            GravatarImageResolutionCacheInstance.INSTANCE.loadIfUnknown(user);
        }
        return url;
    }
}
