package com.mdsbespoke.tailor.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class LiveSiteCheckTest {

    private static AppProperties props(String from, String url, boolean cloud, Boolean secure) {
        return new AppProperties(new AppProperties.Cors(List.of("https://shop.example")), new AppProperties.Media("/data/uploads"), null,
                new AppProperties.Mail(from), null, url, null,
                cloud ? new AppProperties.Cloudinary("c", "k", "s", "f") : new AppProperties.Cloudinary("", "", "", "f"),
                new AppProperties.Sessions(null, null, null, null, secure));
    }

    @Test
    void aFullySetUpSiteHasNothingMissing() {
        assertThat(LiveSiteCheck.problems(props("Shop <hello@shop.example>", "https://shop.example", true, true), true)).isEmpty();
    }

    @Test
    void saysWhenEmailIsMissingEitherWay() {
        assertThat(LiveSiteCheck.problems(props("", "https://shop.example", true, true), true)).singleElement().asString().contains("email is not set up");
        assertThat(LiveSiteCheck.problems(props("Shop <hello@shop.example>", "https://shop.example", true, true), false)).singleElement().asString().contains("email is not set up");
    }

    @Test
    void saysWhenTheAddressIsNotTheRealSite() {
        assertThat(LiveSiteCheck.problems(props("a@b.example", null, true, true), true)).singleElement().asString().contains("APP_PUBLIC_URL");
        assertThat(LiveSiteCheck.problems(props("a@b.example", "http://shop.example", true, true), true)).singleElement().asString().contains("APP_PUBLIC_URL");
    }

    @Test
    void saysWherePhotosAreKeptWithoutCloudinary() {
        assertThat(LiveSiteCheck.problems(props("a@b.example", "https://shop.example", false, true), true)).singleElement().asString().contains("/data/uploads");
    }

    @Test
    void saysWhenTheCookieIsNotHttpsOnly() {
        assertThat(LiveSiteCheck.problems(props("a@b.example", "https://shop.example", true, false), true)).singleElement().asString().contains("cookie");
    }
}
