package com.roxiun.mellow.autoupdate;

import org.junit.Assert;
import org.junit.Test;

public class GitHubUpdaterTest {

    @Test
    public void selectsNewestStableReleaseWithAnOrnitheJar() {
        String json = "[" +
            "{\"tag_name\":\"v8.0.0\",\"prerelease\":true,\"assets\":[{\"name\":\"Stattings-1.8.9-ornithe-8.0.0.jar\"}]}," +
            "{\"tag_name\":\"v7.3.0\",\"assets\":[{\"name\":\"Stattings-1.8.9-ornithe-7.3.0-sources.jar\"}]}," +
            "{\"tag_name\":\"v7.2.0\",\"assets\":[{\"name\":\"Stattings-1.8.9-ornithe-7.2.0.jar\"}]}," +
            "{\"tag_name\":\"v7.2.1\",\"assets\":[{\"name\":\"Stattings-1.8.9-ornithe-7.2.1.jar\"}]}]";
        com.google.gson.JsonArray releases = new com.google.gson.JsonParser().parse(json).getAsJsonArray();
        Assert.assertEquals("v7.2.1",
            GitHubUpdater.findLatestCompatibleVersion(releases).get("tag_name").getAsString());
    }

    @Test
    public void detectsNewerVersions() {
        Assert.assertTrue(
            GitHubUpdater.isRemoteVersionNewer("6.1.1", "6.1.2")
        );
        Assert.assertTrue(
            GitHubUpdater.isRemoteVersionNewer("6.1.1", "7.0.0")
        );
        Assert.assertTrue(
            GitHubUpdater.isRemoteVersionNewer("6.1", "6.1.1")
        );
    }

    @Test
    public void ignoresSameAndOlderVersions() {
        Assert.assertFalse(
            GitHubUpdater.isRemoteVersionNewer("6.1.1", "6.1.1")
        );
        Assert.assertFalse(
            GitHubUpdater.isRemoteVersionNewer("6.1.1", "6.1.0")
        );
        Assert.assertFalse(
            GitHubUpdater.isRemoteVersionNewer("7.0.0", "6.9.9")
        );
        Assert.assertFalse(
            GitHubUpdater.isRemoteVersionNewer("6.1.0", "6.1")
        );
    }
}
