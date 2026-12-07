#include <cassert>
#include <string>
#include "cloudstream_presentation.h"

int main() {
    iptv::Movie movie;
    movie.streamId = "movie-42"; movie.name = "The Film 2024"; movie.title = "The Film";
    movie.icon = "poster.jpg"; movie.categoryId = "movie/top"; movie.year = 2024; movie.rating = 8.2f;
    iptv::MovieInfo mi;
    mi.plot = "A story."; mi.backdrop = "wide.jpg"; mi.genre = "Drama"; mi.durationSeconds = 7200;
    auto m = cloudstream::movieCard("addon-A", movie, &mi);
    assert(m.kind == cloudstream::MediaKind::Movie && m.id == "movie-42");
    assert(m.sourceId == "addon-A" && m.title == "The Film" && m.poster == "poster.jpg");
    assert(m.overview == "A story." && m.backdrop == "wide.jpg" && m.durationSeconds == 7200);
    assert(cloudstream::stableKey(m) == "7:addon-A5:movie8:movie-42");
    assert(cloudstream::metadataCompleteness(m) == 100);
    auto otherSource = cloudstream::movieCard("addon-B", movie, &mi);
    assert(cloudstream::stableKey(otherSource) != cloudstream::stableKey(m));

    iptv::Series series;
    series.seriesId = "show-7"; series.name = "Show"; series.title = "Show";
    series.cover = "cover.jpg"; series.plot = "Series plot"; series.runtimeMinutes = 44;
    iptv::SeriesInfo si;
    si.series = series; si.series.backdrop = "backdrop.jpg"; si.series.genre = "Sci-Fi";
    auto s = cloudstream::seriesCard("addon-B", series, &si);
    assert(s.kind == cloudstream::MediaKind::Series && s.id == "show-7");
    assert(s.durationSeconds == 2640 && s.backdrop == "backdrop.jpg" && s.genres == "Sci-Fi");

    iptv::Episode ep;
    ep.id = "show-7:1:2"; ep.season = 1; ep.number = 2; ep.title = "Second";
    ep.image = "episode.jpg"; ep.durationSeconds = 2700; ep.plot = "Episode plot";
    auto e = cloudstream::episodeCard("addon-B", series, ep);
    assert(e.kind == cloudstream::MediaKind::Episode && e.id == "show-7:1:2");
    assert(e.title == "Second" && e.subtitle == "Show" && e.season == 1 && e.episode == 2);
    assert(e.poster == "episode.jpg" && e.durationSeconds == 2700);
    assert(cloudstream::metadataCompleteness(e) == 57);
    assert(cloudstream::stableKey(e) == "7:addon-B7:episode10:show-7:1:2");
    return 0;
}
