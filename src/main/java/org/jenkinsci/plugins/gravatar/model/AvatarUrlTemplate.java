package org.jenkinsci.plugins.gravatar.model;

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.base.Preconditions.checkState;

import edu.umd.cs.findbugs.annotations.CheckForNull;
import edu.umd.cs.findbugs.annotations.NonNull;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.kohsuke.accmod.Restricted;
import org.kohsuke.accmod.restrictions.NoExternalUse;

/**
 * A URL template for avatar images served by a server other than Gravatar.
 *
 * <p>The template may contain the placeholders {@code {email}}, {@code {md5}}, {@code {userid}} and {@code {size}}.
 * {@code {md5}} is the MD5 hash of the trimmed, lower-case email address, as Gravatar uses it.
 */
@Restricted(NoExternalUse.class)
public final class AvatarUrlTemplate {

    private static final Set<String> PLACEHOLDERS = Set.of("email", "md5", "userid", "size");

    private static final Pattern PLACEHOLDER = Pattern.compile("\\{([^{}]*)}");

    /** Scheme and authority; the authority must not contain placeholders. */
    private static final Pattern ORIGIN =
            Pattern.compile("^(https?)://([^/?#{}]+)(?:[/?#].*)?$", Pattern.CASE_INSENSITIVE);

    private final String template;

    private final String origin;

    private AvatarUrlTemplate(String template, String origin) {
        this.template = template;
        this.origin = origin;
    }

    /**
     * Parses a template.
     *
     * @param template the template
     * @return the parsed template
     * @throws IllegalArgumentException if the template is not valid, see {@link #check(String)}
     */
    @NonNull
    public static AvatarUrlTemplate parse(@NonNull String template) {
        String problem = check(template);
        checkArgument(problem == null, problem);
        Matcher origin = ORIGIN.matcher(template.trim());
        checkState(origin.matches(), "A valid template has an origin");
        return new AvatarUrlTemplate(
                template.trim(), origin.group(1).toLowerCase(Locale.ROOT) + "://" + origin.group(2));
    }

    /**
     * Checks a template.
     *
     * @param template the template
     * @return a description of the problem, or {@code null} if the template is valid
     */
    @CheckForNull
    public static String check(@NonNull String template) {
        checkNotNull(template);
        String trimmed = template.trim();
        if (trimmed.isEmpty()) {
            return "The template is empty.";
        }
        if (!ORIGIN.matcher(trimmed).matches()) {
            return "The template must start with http:// or https:// and a host name without placeholders.";
        }
        Matcher placeholder = PLACEHOLDER.matcher(trimmed);
        while (placeholder.find()) {
            if (!PLACEHOLDERS.contains(placeholder.group(1))) {
                return "Unknown placeholder " + placeholder.group() + ". Use {email}, {md5}, {userid} or {size}.";
            }
        }
        return null;
    }

    /**
     * Returns whether the template uses no placeholder, so every user gets the same image.
     */
    public boolean isConstant() {
        return !PLACEHOLDER.matcher(template).find();
    }

    /**
     * Returns the scheme, host and port of the template, for the Content Security Policy.
     */
    @NonNull
    public String getOrigin() {
        return origin;
    }

    /**
     * Fills in the placeholders.
     *
     * @param email the email address of the user
     * @param userId the Jenkins user ID, or {@code null} if it is not known
     * @param size the image size in pixels
     * @return the image URL
     */
    @NonNull
    public String expand(@NonNull String email, @CheckForNull String userId, int size) {
        checkNotNull(email);
        checkArgument(size > 0, "Only positive sizes are allowed.");
        String trimmedEmail = email.trim();
        Matcher placeholder = PLACEHOLDER.matcher(template);
        StringBuilder url = new StringBuilder();
        while (placeholder.find()) {
            String value = switch (placeholder.group(1)) {
                case "email" -> encode(trimmedEmail);
                case "md5" -> Gravatar.emailHash(trimmedEmail);
                case "userid" -> encode(userId == null ? "" : userId);
                case "size" -> Integer.toString(size);
                default -> throw new IllegalStateException("Unchecked placeholder " + placeholder.group());
            };
            placeholder.appendReplacement(url, Matcher.quoteReplacement(value));
        }
        placeholder.appendTail(url);
        return url.toString();
    }

    @Override
    public String toString() {
        return template;
    }

    private static String encode(String value) {
        // URLEncoder encodes for forms; a space must be %20 in a path.
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }
}
