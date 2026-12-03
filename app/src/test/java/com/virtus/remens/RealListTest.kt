package com.virtus.remens

import com.virtus.remens.data.DrugList
import com.virtus.remens.data.MedCategory
import com.virtus.remens.scan.OnlineLookup
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

class RealListTest {
    @Test fun realTitckList() {
        val src = File("/tmp/real.tsv"); assumeTrue(src.exists())
        val dir = java.nio.file.Files.createTempDirectory("remens").toFile()
        src.copyTo(File(dir, "ilac_listesi.tsv"))
        val ctx = object : android.content.ContextWrapper(null) { override fun getFilesDir() = dir }
        assertTrue(DrugList.count(ctx) > 20000)
        val parol = DrugList.search(ctx, "PAROL 500").first()
        val c = OnlineLookup.local(ctx, parol.barcode)!!
        println("${c.name} | ${c.ingredient} | ${c.strength} | ${c.form} | ${c.category}")
        assertEquals("parasetamol", c.ingredient)
        assertEquals(MedCategory.PAIN, c.category)
        val aug = DrugList.search(ctx, "AUGMENTIN").first()
        assertEquals(MedCategory.ANTIBIOTIC, OnlineLookup.local(ctx, aug.barcode)!!.category)
    }
}
