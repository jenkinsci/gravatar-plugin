package org.jenkinsci.plugins.gravatar.factory;

import hudson.init.InitMilestone;
import hudson.init.Initializer;
import jenkins.security.csp.AvatarContributor;
import org.jenkinsci.plugins.gravatar.model.Gravatar;
import org.jenkinsci.plugins.gravatar.model.Gravatar.DefaultImage;
import org.kohsuke.accmod.restrictions.suppressions.SuppressRestrictedWarnings;

public class GravatarFactory {

    public Gravatar verifyingGravatar() {
        return gravatar().setDefaultImage(DefaultImage.HTTP_404);
    }

    public Gravatar userGravatar() {
        return gravatar().setDefaultImage(DefaultImage.MYSTERY_MAN);
    }

    public Gravatar testGravatar() {
        return new Gravatar().setDefaultImage(DefaultImage.HTTP_404);
    }

    private Gravatar gravatar() {
        return new Gravatar().setHttps(true);
    }

    /**
     * Allow loading images from Gravatar HTTPS URLs in Content Security Policy.
     */
    @Initializer(after = InitMilestone.SYSTEM_CONFIG_ADAPTED)
    @SuppressRestrictedWarnings(AvatarContributor.class)
    public static void allowGravatarDomainForCSP() {
        AvatarContributor.allow(Gravatar.HTTPS_URL);
    }
}
