<div align="center">
  <a href="https://github.com/notarealpie/ViViXtended/releases">
    <img src="assets/bannerofficial.png" alt="ViViX Banner" style="display: block; margin: 0 auto; max-width: 100%"/>
  </a>
  <br>
  <h1>ViViX (ViViXtended)</h1>
  <h3>Material 3 Expressive YouTube Music &amp; JioSaavn Client — Extended Edition</h3>

  <p>
    <a href="https://github.com/notarealpie/ViViXtended/releases/latest">
      <img src="https://img.shields.io/github/v/release/notarealpie/ViViXtended?label=Stable&style=for-the-badge&color=4CAF50" alt="Latest Stable Release">
    </a>
    <a href="https://github.com/notarealpie/ViViXtended/releases">
      <img src="https://img.shields.io/github/v/release/notarealpie/ViViXtended?include_prereleases&label=Beta&style=for-the-badge&color=9C27B0" alt="Latest Beta Release">
    </a>
    <a href="https://github.com/notarealpie/ViViXtended/releases">
      <img src="https://img.shields.io/github/downloads/notarealpie/ViViXtended/total?style=for-the-badge&color=2196F3" alt="Downloads">
    </a>
    <a href="LICENSE">
      <img src="https://img.shields.io/github/license/notarealpie/ViViXtended?style=for-the-badge" alt="GPL-3.0 License">
    </a>
  </p>

  <p>
    <b>Maintained by <a href="https://github.com/notarealpie">@notarealpie</a></b> &middot; Built upon <a href="https://github.com/vivizzz007/vivi-music">Vivi Music 7.0.4</a> by <a href="https://github.com/vivizzz007">@vivizzz007</a>
  </p>
</div>

<hr>

<h2>🎵 About ViViX</h2>

<table align="center" width="100%">
  <tr valign="middle">
    <td width="60%" align="left">
      <p>✨ <b>ViViX</b> (<code>pie.vivi.xtended</code>) is an enhanced, Material 3 Expressive fork of <strong>Vivi Music</strong> designed for daily listening out of the box.</p>
      <p>Fresh installs launch with a curated <b>Vibrant Pure Black AMOLED</b> setup, bundled <b>Google Sans Flex</b> typography with on-demand font downloads, redesigned M3E player/queue/menu/stats surfaces, upgraded audio normalization and smoothstep crossfade curves, <b>Pie Signature</b> synced lyrics, offline multi-script romanization, and persistent AI translation caching — all backed by ad-free YouTube Music and <code>JioSaavn (via vivimusic)</code> streaming.</p>
      <blockquote>
        <b>🎵 Curated defaults, expressive Material 3 polish, and clean audio engineering — ViViX.</b>
      </blockquote>
    </td>
    <td width="40%" align="center">
      <p>🎨 <b>Vibrant AMOLED &amp; Google Sans Flex</b><br><small>Ships ready out of the box with curated defaults while preserving existing user setups.</small></p>
      <hr width="80%">
      <p>🎧 <b>Upgraded Audio Engine</b><br><small>Zero-spike playback start, soft-knee peak limiting, ReplayGain ceiling, and smoothstep crossfade.</small></p>
      <hr width="80%">
      <p>🛡️ <b>100% Local &amp; Open Source</b><br><small>Zero trackers or telemetry. Available in both GMS (Cast) and F-Droid-friendly FOSS builds.</small></p>
    </td>
  </tr>
</table>

<hr>

<h2>🚀 What Makes ViViX Extended</h2>

<table align="center" width="100%">
  <tr valign="top">
    <td width="50%">
      <h3>🎛️ Curated Defaults &amp; Typography</h3>
      <ul>
        <li><b>Out-of-the-Box Preset (<code>ViViXDefaults</code>):</b> Fresh installs come pre-configured with <b>Vibrant</b> Material Theme palette, <b>Pure Black</b> AMOLED dark mode &amp; mini player, <b>Floating Navigation Bar</b>, <b>Apple Music</b> player backdrop, <b>Live Mesh</b> mini player, <b>Wavy</b> 1.0dp slider, 8dp artwork corners, <b>Pie Signature</b> glow lyrics, <b>6.6s Smoothstep</b> crossfade, hidden YouTube Shorts, 30-day history, and <b>Weekly Auto Backup</b> enabled.</li>
        <li><b>Google Sans Flex Default Font:</b> Bundled <b>Google Sans Flex</b> variable font (<code>ROND</code>, <code>opsz</code>, <code>slnt</code>, <code>wdth</code>, <code>wght</code>) as the sole pre-packed font to keep the APK lean.</li>
        <li><b>On-Demand Downloadable Fonts:</b> Pre-packed <i>Outfit</i>, <i>Plus Jakarta Sans</i>, and <i>Poppins</i> TTFs were removed from the APK and can now be downloaded or removed with one tap in <b>Appearance &rarr; Font</b>, alongside multi-weight custom font imports.</li>
      </ul>
    </td>
    <td width="50%">
      <h3>✨ Material 3 Expressive Redesigns</h3>
      <ul>
        <li><b>Expanded Player &amp; Queue:</b> M3E connected <code>FloatingToolbar</code> strips, circular header controls, 16dp collapse FAB, 48dp touch targets, dynamic fullscreen lyrics toggle, and spring bounds crash guards.</li>
        <li><b>Player &amp; Lyrics 3-Dot Sheets:</b> Redesigned bottom-sheet menus with M3E header cards, connected quick actions, Segmented Lists, pure black surfaces, and <b>New AI translation</b> cache bypass.</li>
        <li><b>Library, Detail Screens &amp; Stats:</b> Redesigned Library Mix bento tiles &amp; carousels, Album/Artist/Playlist headers, Stats charts, and Material Theme <b>Palette Style</b> selector (Tonal Spot, Vibrant, Expressive, Rainbow, Content, Monochrome).</li>
      </ul>
    </td>
  </tr>
  <tr valign="top">
    <td width="50%">
      <h3>🔊 Audio Engine &amp; Playback</h3>
      <ul>
        <li><b>Zero-Spike Playback Start:</b> Atomic volume initialization and mute-before-ducking prevent brief loud bursts when tracks begin.</li>
        <li><b>Smarter Audio Normalization:</b> Soft-knee peak limiting and ReplayGain ceiling attenuation avoid sudden loudness surges on dynamic tracks.</li>
        <li><b>Smoothstep Crossfade Curves:</b> Synchronized dual-player pre-buffering with Smoothstep transitions cleanly tuned across tracks.</li>
        <li><b>Custom Slider Thickness:</b> Adjustable thickness across Classic, Squiggly, Wavy, and Expressive progress sliders with preserved wave amplitude.</li>
      </ul>
    </td>
    <td width="50%">
      <h3>📝 Pie Lyrics, Romanization &amp; AI</h3>
      <ul>
        <li><b>Pie &amp; Pie Signature Lyrics:</b> Custom expressive lyrics animation modes with optional glow, <b>Accent color lyrics</b>, and <b>Bold lyrics</b> toggles.</li>
        <li><b>Offline Multi-Script Romanization:</b> Offline romanization for <b>Arabic, Urdu, Punjabi, and Hindi</b> with lexicon/morphology rules plus RTL &amp; complex-script word-sync in Apple Lyrics style.</li>
        <li><b>Persistent AI Translation &amp; Transcription:</b> Independent translation/transcription switches with on-disk &amp; database caching, searchable Custom OpenAI endpoint model picker, and storage cache controls.</li>
        <li><b>Stability Fixes:</b> Android &lt; 15 TTML <code>List.removeLast()</code> fix, Setup privacy timeout + offline fallback, and Search/Home layout &amp; IME fixes.</li>
      </ul>
    </td>
  </tr>
</table>

<hr>

<h2>🎶 Core Features (Vivi Music 7.0.4 Base)</h2>

<ul>
  <li><b>High-Quality Streaming:</b> Ad-free YouTube &amp; YouTube Music playback up to <b>256+ kbps</b> (YouTube Premium itag 141 across Wi-Fi and mobile data), HD (1280x720) artwork, and <b>320kbps <code>JioSaavn (via vivimusic)</code></b> catalog streaming with scored matching &amp; LRU caching.</li>
  <li><b>Lyrics Providers:</b> Prioritized fast lyrics (<code>lrc.red</code> &amp; LRCLIB first), <b>LrcAPI (<code>api.lrc.cx</code>)</b>, upgraded <b>YouLyPlus v5.1.0</b>, and Master AI translation / AI-ML API support.</li>
  <li><b>Discovery &amp; Library:</b> Connected M3E Voice Search, progressive FFT Shazam music recognition, Spotify / YouTube Music / Apple Music playlist link import, and story-style Wrapped with shareable ATM card.</li>
  <li><b>Personalization &amp; Offline:</b> Frosted blur chrome &amp; Apple Music mini player, live Display Density scaling, Settings search with jump-to highlight, local downloads, Discord RPC, Last.fm scrobbling, and in-app OTA updater.</li>
</ul>

<hr>

<h2>📦 Build Variants (GMS vs FOSS)</h2>

<table>
  <tr>
    <th>Variant</th>
    <th>APK File</th>
    <th>Included Features</th>
  </tr>
  <tr>
    <td><b>GMS</b></td>
    <td><code>vivi.apk</code></td>
    <td>Standard Android build with <b>Google Cast</b> support, Cast settings toggle, and direct in-app APK updater installs.</td>
  </tr>
  <tr>
    <td><b>FOSS</b></td>
    <td><code>izzydroid-universal-foss-release.apk</code></td>
    <td>De-Googled / F-Droid &amp; IzzyOnDroid compatible build without proprietary Google Cast SDKs or <code>REQUEST_INSTALL_PACKAGES</code> permission (~1.5 MB smaller).</td>
  </tr>
</table>

<hr>

<h2>📸 Screenshots</h2>

<table align="center">
  <tr valign="top">
    <td align="center">
      <b>Player</b><br><br>
      <img src="assets/screenshots/1.png" width="220" alt="Player Screen 1" />
    </td>
    <td align="center">
      <b>Player</b><br><br>
      <img src="assets/screenshots/2.png" width="220" alt="Player Screen 2" />
    </td>
    <td align="center">
      <b>Artist Screen</b><br><br>
      <img src="assets/screenshots/3.png" width="220" alt="Artist Screen" />
    </td>
  </tr>
  <tr valign="top">
    <td align="center">
      <b>Album Page</b><br><br>
      <img src="assets/screenshots/4.png" width="220" alt="Album Page" />
    </td>
    <td align="center">
      <b>Search Section</b><br><br>
      <img src="assets/screenshots/5.png" width="220" alt="Search Section" />
    </td>
    <td align="center">
      <b>Home Page</b><br><br>
      <img src="assets/screenshots/6.png" width="220" alt="Home Page" />
    </td>
  </tr>
  <tr valign="top">
    <td align="center">
      <b>Built-in Updater</b><br><br>
      <img src="assets/screenshots/7.png" width="220" alt="Built-in Updater" />
    </td>
    <td align="center">
      <b>Audio Control Section</b><br><br>
      <img src="assets/screenshots/8.png" width="220" alt="Audio Control Section" />
    </td>
    <td></td>
  </tr>
</table>

<hr>

<h2>🚗 Android Auto Setup</h2>

<p>If ViViX doesn't appear in Android Auto:</p>

<ol>
  <li>Open <strong>Android Auto</strong> on your phone</li>
  <li>Tap the <strong>menu</strong> and go to <strong>Settings</strong></li>
  <li>Scroll to the bottom and tap <strong>Version</strong> multiple times to enable Developer Settings</li>
  <li>Tap the <strong>three dots menu</strong> (&vellip;) at the top-right &rarr; <strong>Developer settings</strong></li>
  <li>Enable <strong>Unknown sources</strong>, then restart Android Auto</li>
</ol>

<hr>

<h2>🤝 Contributing</h2>

<ol>
  <li>Fork the repository</li>
  <li>Create your feature branch (<code>git checkout -b feature/AmazingFeature</code>)</li>
  <li>Commit your changes</li>
  <li>Push to the branch and open a Pull Request against <code>vivialpha</code></li>
</ol>

<hr>

<h2>🛡️ Privacy, Disclaimer &amp; License</h2>

<ul>
  <li><strong>Zero Tracking:</strong> ViViX does not collect, sell, or transmit personal analytics or listening telemetry. Libraries, settings, backups, and caches remain on your device.</li>
  <li><strong>Disclaimer:</strong> Not affiliated with, funded, authorized, or endorsed by YouTube, Google LLC, JioSaavn, Shazam, or Spotify. All trademarks belong to their respective owners.</li>
  <li><strong>License &amp; Reuse:</strong> Licensed under <a href="LICENSE">GPL-3.0</a>. Derivative works must remain open source under GPL-3.0 and follow <a href="rules.md">rules.md</a> (including <code>JioSaavn (via vivimusic)</code> attribution).</li>
</ul>

<hr>

<div align="center">

  <h2>🙏 Credits &amp; Foundational Projects</h2>

  <table border="0" cellpadding="10" cellspacing="0" width="92%">
    <tr valign="top">
      <td width="48%" align="left">
        <b>✨ ViViX &amp; Upstream Maintainers</b>
        <ul>
          <li><strong><a href="https://github.com/notarealpie">@notarealpie</a></strong> — Creator &amp; maintainer of <strong>ViViX (ViViXtended)</strong>: curated defaults preset, Google Sans Flex &amp; downloadable fonts, M3 Expressive Player/Queue/Menus/Stats &amp; Palette themes, Pie lyrics, audio engine normalization/crossfade fixes, offline Arabic/Urdu/Punjabi/Hindi romanization, persistent AI caching, and upstream PRs (<code>#1096</code>, <code>#1102</code>–<code>#1107</code>).</li>
          <li><strong><a href="https://github.com/vivizzz007">@vivizzz007</a></strong> — Creator of <strong><a href="https://github.com/vivizzz007/vivi-music">Vivi Music</a></strong> (base architecture, <code>JioSaavn (via vivimusic)</code> streaming, Library Mix &amp; Search M3E, Wrapped redesign, YouLyPlus v5.1.0, LrcAPI, Shazam, frosted UI). Support upstream on <a href="https://ko-fi.com/vividhpashokan">Ko-fi</a>.</li>
          <li><strong><a href="https://github.com/Lookoff-AIMLAPI">@Lookoff-AIMLAPI</a></strong> — AI/ML API lyrics translation provider (upstream <code>#1097</code>).</li>
        </ul>
      </td>
      <td width="52%" align="left">
        <b>🎖️ Open-Source Foundations</b>
        <ul>
          <li><strong><a href="https://github.com/mostafaalagamy/Metrolist">Metrolist</a></strong> — Foundational Material You YouTube Music architecture by Mostafa Alagamy.</li>
          <li><strong><a href="https://github.com/ZemerTeam/zemer-cipher">@Zemer</a></strong> — Playback cipher research &amp; methods.</li>
          <li><strong><a href="https://github.com/binimum/am-lyrics">AM-Lyrics</a></strong> &amp; <strong><a href="https://github.com/better-lyrics/better-lyrics">Better Lyrics</a></strong> — Synced TTML &amp; YouTube Music lyrics integrations.</li>
          <li><strong><a href="https://github.com/ibratabian17/YouLyPlus">YouLyPlus</a></strong> &amp; <strong><a href="https://github.com/better-lyrics/unison">Unison</a></strong> — Lyrics styling and visualizers.</li>
          <li><strong><a href="https://github.com/ajayyy/SponsorBlock">SponsorBlock</a></strong> — Skipping sponsored &amp; non-music segments.</li>
        </ul>
      </td>
    </tr>
  </table>

  <br>
  <p>⭐ Star <a href="https://github.com/notarealpie/ViViXtended">ViViXtended</a> &amp; <a href="https://github.com/vivizzz007/vivi-music">Vivi Music</a> if you enjoy the project!</p>
</div>
