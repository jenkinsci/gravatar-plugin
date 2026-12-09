package org.jenkinsci.plugins.gravatar.model;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;
import org.kohsuke.accmod.Restricted;
import org.kohsuke.accmod.restrictions.NoExternalUse;

/**
 * Builds Gravatar image URLs.
 *
 * @see <a href="https://docs.gravatar.com/api/avatars/images/">Gravatar image requests</a>
 */
@Restricted(NoExternalUse.class)
public class Gravatar {

    public static final String HTTP_URL = "http://www.gravatar.com/avatar/";

    public static final String HTTPS_URL = "https://secure.gravatar.com/avatar/";

    private static final String FILE_TYPE_EXTENSION = ".jpg";

    /** Size Gravatar serves when no size is requested. */
    public static final int DEFAULT_SIZE = 80;

    /** Largest size Gravatar serves. */
    public static final int MAX_SIZE = 2048;

    /**
     * What Gravatar returns when there is no image for an email address.
     */
    public enum DefaultImage {
        /** Respond with HTTP 404 instead of an image. */
        HTTP_404("404"),
        /** A simple, cartoon-style silhouetted outline of a person. */
        MYSTERY_MAN("mm");

        private final String code;

        DefaultImage(String code) {
            this.code = code;
        }

        public String getKey() {
            return code;
        }
    }

    private boolean https;

    private int size = DEFAULT_SIZE;

    private DefaultImage defaultImage;

    public Gravatar setHttps(boolean https) {
        this.https = https;
        return this;
    }

    public Gravatar setSize(int size) {
        if (size < 1 || size > MAX_SIZE) {
            throw new IllegalArgumentException("Size must be between 1 and " + MAX_SIZE + ".");
        }
        this.size = size;
        return this;
    }

    public Gravatar setDefaultImage(DefaultImage defaultImage) {
        this.defaultImage = defaultImage;
        return this;
    }

    /**
     * Returns the Gravatar image URL for an email address.
     *
     * @param email the email address
     * @return the image URL
     */
    public String getUrl(String email) {
        if (email == null) {
            throw new IllegalArgumentException("Email can't be null.");
        }

        StringBuilder url = new StringBuilder(https ? HTTPS_URL : HTTP_URL)
                .append(emailHash(email))
                .append(FILE_TYPE_EXTENSION);

        char separator = '?';
        if (size != DEFAULT_SIZE) {
            url.append(separator).append("s=").append(size);
            separator = '&';
        }
        if (defaultImage != null) {
            url.append(separator).append("d=").append(defaultImage.getKey());
        }
        return url.toString();
    }

    /**
     * Returns the hash Gravatar uses for an email address: the MD5 of the trimmed, lower-case address.
     */
    static String emailHash(String email) {
        return md5Hex(email.trim().toLowerCase(Locale.ROOT));
    }

    private static String md5Hex(String value) {
        try {
            MessageDigest md5 = MessageDigest.getInstance("MD5");
            return HexFormat.of().formatHex(md5.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            // Every Java platform is required to support MD5.
            throw new IllegalStateException(e);
        }
    }
}
