package com.mokamusic.player.diagnostics
import org.junit.Assert.*
import org.junit.Test
import java.nio.file.Files
class ResearchRetentionTest {
 @Test fun rotatesAndBounds() {
  val dir=Files.createTempDirectory("kt").toFile()
  try {
   for(i in 0..ResearchRetention.ARCHIVES+2) ResearchRetention.rotate(dir).writeText(i.toString())
   assertEquals((ResearchRetention.ARCHIVES+2).toString(),ResearchRetention.file(dir,0).readText())
   assertEquals("2",ResearchRetention.file(dir,ResearchRetention.ARCHIVES).readText())
   assertEquals(ResearchRetention.ARCHIVES+1,dir.listFiles()!!.size)
  } finally {dir.deleteRecursively()}
 }
}
