package com.example

import com.example.data.lyrics.Id3LyricsExtractor
import com.example.data.lyrics.LyricsParser
import com.example.data.model.AudioTrack
import com.example.data.model.EqualizerState
import com.example.data.model.TrackSortOrder
import com.example.ui.viewmodel.SonvaLibraryViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

class LyricsAndEqualizerTest {

  @Test
  fun `parses LRC timestamps and resolves active line index`() {
    val lrc = """
      [ti:Test]
      [00:05.00]First line
      [00:12.50][00:30.00]Chorus line
      [00:20.00]Verse two
    """.trimIndent()

    val lines = LyricsParser.parseSmart(lrc)
    assertEquals(4, lines.size)
    assertEquals(5_000L, lines[0].timeMs)
    assertEquals("First line", lines[0].text)
    assertEquals(30_000L, lines[3].timeMs)

    assertEquals(-1, LyricsParser.findActiveLineIndex(lines, 1_000L))
    assertEquals(0, LyricsParser.findActiveLineIndex(lines, 6_000L))
    assertEquals(1, LyricsParser.findActiveLineIndex(lines, 15_000L))
    assertEquals(3, LyricsParser.findActiveLineIndex(lines, 35_000L))
  }

  @Test
  fun `parses SRT subtitle blocks cleanly`() {
    val srt = """
      1
      00:00:02,000 --> 00:00:05,000
      <i>Hello world</i>

      2
      00:01:05,500 --> 00:01:10,000
      Second line here
    """.trimIndent()

    val lines = LyricsParser.parseLrcOrSrt(srt)
    assertEquals(2, lines.size)
    assertEquals(2_000L, lines[0].timeMs)
    assertEquals("Hello world", lines[0].text)
    assertEquals(65_500L, lines[1].timeMs)
  }

  @Test
  fun `extracts USLT lyrics from ID3v2_3 byte stream`() {
    val payload = ByteArrayOutputStream().apply {
      write(3) // UTF-8
      write("eng".toByteArray(Charsets.ISO_8859_1))
      write(0) // empty descriptor terminator
      write("Midnight rhythm in the glass".toByteArray(Charsets.UTF_8))
    }.toByteArray()

    val frame = ByteArrayOutputStream().apply {
      write("USLT".toByteArray(Charsets.ISO_8859_1))
      write((payload.size shr 24) and 0xFF)
      write((payload.size shr 16) and 0xFF)
      write((payload.size shr 8) and 0xFF)
      write(payload.size and 0xFF)
      write(0); write(0) // flags
      write(payload)
    }.toByteArray()

    val id3 = ByteArrayOutputStream().apply {
      write("ID3".toByteArray(Charsets.ISO_8859_1))
      write(3); write(0); write(0) // v2.3.0
      val sz = frame.size
      // syncsafe size
      write((sz shr 21) and 0x7F)
      write((sz shr 14) and 0x7F)
      write((sz shr 7) and 0x7F)
      write(sz and 0x7F)
      write(frame)
    }.toByteArray()

    val extracted = Id3LyricsExtractor.extractFromStream(ByteArrayInputStream(id3))
    assertEquals("Midnight rhythm in the glass", extracted)
  }

  @Test
  fun `maps 10 UI EQ bands plus bass and treble tilt to 5 native bands`() {
    val uiBands = listOf(6f, 4f, 0f, 0f, 0f, 0f, 0f, 2f, 4f, 6f)
    val nativeFreqs = intArrayOf(60, 230, 910, 3600, 14000)

    val mapped = EqualizerState.mapUiBandsToNativeBands(
      uiBandsDb = uiBands,
      bassDb = 5f,
      trebleDb = 4f,
      nativeCenterFreqsHz = nativeFreqs,
    )

    assertEquals(5, mapped.size)
    // Bass bands receive positive bassDb boost
    assertTrue(mapped[0] > 6f)
    // Mid band remains neutral
    assertEquals(0f, mapped[2], 0.01f)
    // High band receives positive treble tilt
    assertTrue(mapped[4] > 6f)
  }

  @Test
  fun `filters and sorts audio tracks by query and saved order`() {
    val tracks = listOf(
      AudioTrack(id = "1", uri = "u1", title = "Zeta", artist = "Beta", album = ""),
      AudioTrack(id = "2", uri = "u2", title = "Alpha", artist = "Gamma", album = ""),
      AudioTrack(id = "3", uri = "u3", title = "Moonlight", artist = "Alpha Artist", album = ""),
    )

    val byTitle = SonvaLibraryViewModel.filterAndSortTracks(tracks, "", TrackSortOrder.TITLE, emptyList())
    assertEquals(listOf("2", "3", "1"), byTitle.map { it.id })

    val bySearch = SonvaLibraryViewModel.filterAndSortTracks(tracks, "alpha", TrackSortOrder.DEFAULT, emptyList())
    assertEquals(listOf("2", "3"), bySearch.map { it.id })

    val byCustomOrder = SonvaLibraryViewModel.filterAndSortTracks(
      tracks,
      "",
      TrackSortOrder.DEFAULT,
      listOf("3", "1", "2")
    )
    assertEquals(listOf("3", "1", "2"), byCustomOrder.map { it.id })
  }
}
