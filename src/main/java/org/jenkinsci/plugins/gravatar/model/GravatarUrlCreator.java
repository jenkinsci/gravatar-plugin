package org.jenkinsci.plugins.gravatar.model;

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;

import com.google.common.annotations.VisibleForTesting;
import edu.umd.cs.findbugs.annotations.CheckForNull;
import org.jenkinsci.plugins.gravatar.GravatarConfiguration;
import org.jenkinsci.plugins.gravatar.factory.GravatarFactory;

public class GravatarUrlCreator {

    private final String email;

    @CheckForNull
    private final String userId;

    private GravatarUrlCreator(String email, @CheckForNull String userId) {
        this.email = email;
        this.userId = userId;
    }

    public static GravatarUrlCreator of(GravatarUser user) {
        checkNotNull(user);
        checkArgument(user.emailAddress().isPresent(), "Only users with e-mail address are supported");
        return new GravatarUrlCreator(user.emailAddress().get(), user.userId());
    }

    public String buildUrlForSize(int size) {
        checkArgument(size > 0, "Only positive sizes are allowed.");
        var template = template();
        if (template != null) {
            return template.expand(email, userId, size);
        }
        return gravatar().setSize(size).getUrl(email);
    }

    /**
     * Returns the URL to request to find out whether the user has an image.
     * For Gravatar, it asks for a 404 response instead of the default image.
     */
    public String verificationUrl() {
        var template = template();
        if (template != null) {
            return template.expand(email, userId, Gravatar.DEFAULT_SIZE);
        }
        return verifyingGravatar().getUrl(email);
    }

    @VisibleForTesting
    Gravatar gravatar() {
        return new GravatarFactory().userGravatar();
    }

    @VisibleForTesting
    Gravatar verifyingGravatar() {
        return new GravatarFactory().verifyingGravatar();
    }

    @VisibleForTesting
    @CheckForNull
    AvatarUrlTemplate template() {
        return GravatarConfiguration.currentTemplate();
    }
}
