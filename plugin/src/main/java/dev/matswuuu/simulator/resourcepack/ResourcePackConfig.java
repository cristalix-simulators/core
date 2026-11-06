package dev.matswuuu.simulator.resourcepack;

import lombok.Data;

@Data
public class ResourcePackConfig {

    /**
     * Direct resource pack URL. When blank, the URL is built from {@link #autoRpUrl}
     * using the latest commit of {@link #assetsGitBranch} in {@link #assetsGitUrl}.
     */
    private String url;
    private String hash;

    private String assetsGitUrl;
    private String assetsGitBranch = "main";
    private String assetsGitUsername;
    /**
     * Password or access token.
     */
    private String assetsGitPassword;

    /**
     * Resource pack URL template; {@code %commit%} is replaced with the latest commit id.
     */
    private String autoRpUrl;
    /**
     * How many latest commits of {@link #assetsGitBranch} to try, newest first, when building
     * the URL from {@link #autoRpUrl}. Older commits are used when the pack for a newer one
     * cannot be downloaded yet.
     */
    private int assetsCommitCount = 1;

    public void setUrl(String url) {
        this.url = fixStorageHost(url);
    }

    public void setAutoRpUrl(String autoRpUrl) {
        this.autoRpUrl = fixStorageHost(autoRpUrl);
    }

    private static String fixStorageHost(String url) {
        return url == null ? null : url.replace("rustorage", "storage");
    }

}
