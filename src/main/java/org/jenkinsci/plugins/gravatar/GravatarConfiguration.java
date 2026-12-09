package org.jenkinsci.plugins.gravatar;

import edu.umd.cs.findbugs.annotations.CheckForNull;
import edu.umd.cs.findbugs.annotations.NonNull;
import hudson.Extension;
import hudson.ExtensionList;
import hudson.Util;
import hudson.init.InitMilestone;
import hudson.init.Initializer;
import hudson.util.FormValidation;
import java.util.Objects;
import jenkins.model.GlobalConfiguration;
import jenkins.model.Jenkins;
import jenkins.security.csp.AvatarContributor;
import net.sf.json.JSONObject;
import org.jenkinsci.Symbol;
import org.jenkinsci.plugins.gravatar.cache.GravatarImageResolutionCacheInstance;
import org.jenkinsci.plugins.gravatar.cache.PeriodicGravatarImageResolutionCacheFillingWorker;
import org.jenkinsci.plugins.gravatar.model.AvatarUrlTemplate;
import org.kohsuke.accmod.Restricted;
import org.kohsuke.accmod.restrictions.NoExternalUse;
import org.kohsuke.accmod.restrictions.suppressions.SuppressRestrictedWarnings;
import org.kohsuke.stapler.DataBoundSetter;
import org.kohsuke.stapler.QueryParameter;
import org.kohsuke.stapler.StaplerRequest2;
import org.kohsuke.stapler.verb.POST;

/**
 * Global settings of the plugin.
 */
@Extension
@Symbol("gravatar")
public class GravatarConfiguration extends GlobalConfiguration {

    /** Template for avatar URLs of another server, or {@code null} to use Gravatar. */
    @CheckForNull
    private String avatarUrlTemplate;

    public GravatarConfiguration() {
        load();
    }

    @NonNull
    public static GravatarConfiguration get() {
        return ExtensionList.lookupSingleton(GravatarConfiguration.class);
    }

    /**
     * Returns the configured avatar URL template, or {@code null} to use Gravatar.
     * Also {@code null} when Jenkins is not running, as in unit tests.
     */
    @CheckForNull
    @Restricted(NoExternalUse.class)
    public static AvatarUrlTemplate currentTemplate() {
        if (Jenkins.getInstanceOrNull() == null) {
            return null;
        }
        var configuration = ExtensionList.lookup(GravatarConfiguration.class).get(GravatarConfiguration.class);
        return configuration == null ? null : configuration.template();
    }

    @CheckForNull
    public String getAvatarUrlTemplate() {
        return avatarUrlTemplate;
    }

    /**
     * Sets the template for avatar URLs of another server. Empty means Gravatar.
     *
     * @throws IllegalArgumentException if the template is not valid
     */
    @DataBoundSetter
    public void setAvatarUrlTemplate(@CheckForNull String avatarUrlTemplate) {
        String template = Util.fixEmptyAndTrim(avatarUrlTemplate);
        if (template != null) {
            String problem = AvatarUrlTemplate.check(template);
            if (problem != null) {
                throw new IllegalArgumentException(problem);
            }
        }
        if (Objects.equals(template, this.avatarUrlTemplate)) {
            return;
        }
        this.avatarUrlTemplate = template;
        save();
        allowTemplateOrigin();
        // Images known for the previous server may not exist on the new one, so look them all up again.
        GravatarImageResolutionCacheInstance.INSTANCE.invalidateAll();
        ExtensionList.lookupSingleton(PeriodicGravatarImageResolutionCacheFillingWorker.class)
                .doRun();
    }

    @Override
    public boolean configure(StaplerRequest2 req, JSONObject json) throws FormException {
        String template = Util.fixEmptyAndTrim(json.optString("avatarUrlTemplate"));
        if (template != null) {
            String problem = AvatarUrlTemplate.check(template);
            if (problem != null) {
                throw new FormException(problem, "avatarUrlTemplate");
            }
        }
        return super.configure(req, json);
    }

    @POST
    public FormValidation doCheckAvatarUrlTemplate(@QueryParameter String value) {
        Jenkins.get().checkPermission(Jenkins.ADMINISTER);
        String template = Util.fixEmptyAndTrim(value);
        if (template == null) {
            return FormValidation.ok();
        }
        String problem = AvatarUrlTemplate.check(template);
        if (problem != null) {
            return FormValidation.error(problem);
        }
        if (AvatarUrlTemplate.parse(template).isConstant()) {
            return FormValidation.warning("The template has no placeholder, so all users get the same image.");
        }
        return FormValidation.ok();
    }

    @CheckForNull
    AvatarUrlTemplate template() {
        String template = Util.fixEmptyAndTrim(avatarUrlTemplate);
        if (template == null || AvatarUrlTemplate.check(template) != null) {
            return null;
        }
        return AvatarUrlTemplate.parse(template);
    }

    /**
     * Allow loading images from the configured server in Content Security Policy.
     */
    @Initializer(after = InitMilestone.SYSTEM_CONFIG_ADAPTED)
    public static void allowTemplateOriginForCSP() {
        get().allowTemplateOrigin();
    }

    @SuppressRestrictedWarnings(AvatarContributor.class)
    private void allowTemplateOrigin() {
        var template = template();
        if (template != null) {
            AvatarContributor.allow(template.getOrigin());
        }
    }
}
