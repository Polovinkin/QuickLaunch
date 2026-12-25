package com.polovinkin.quicklaunch.index

import android.content.ComponentName
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream

class IndexStoreTest {
    @Test fun readsV3CacheWithAltLabels() {
        val bytes = ByteArrayOutputStream().also { baos ->
            val out = DataOutputStream(baos)
            out.writeInt(0x514C5831) // MAGIC "QLX1"
            out.writeShort(3) // v3
            out.writeShort(2) // count

            // Entry 1: Russian primary, English + German alternates
            out.writeLong(0L)
            out.writeUTF("com.sec.calc")
            out.writeUTF("Main")
            out.writeUTF("Калькулятор")
            out.writeByte(0)
            out.writeFloat(0.75f)
            out.writeByte(2)
            out.writeUTF("Calculator")
            out.writeUTF("Rechner")

            // Entry 2: no alternates, work + paused
            out.writeLong(10L)
            out.writeUTF("org.telegram")
            out.writeUTF("Launch")
            out.writeUTF("Telegram")
            out.writeByte(3)
            out.writeFloat(0.25f)
            out.writeByte(0)
        }.toByteArray()

        val loaded = IndexStore.readFrom(DataInputStream(ByteArrayInputStream(bytes)))
        assertNotNull(loaded)
        assertEquals(2, loaded!!.size)

        assertEquals("Калькулятор", loaded[0].label)
        assertEquals(listOf("Calculator", "Rechner"), loaded[0].altLabels)
        assertEquals(2, loaded[0].altSearchLabels.size)
        assertEquals("calculator", loaded[0].altSearchLabels[0].norm)
        assertEquals("rechner", loaded[0].altSearchLabels[1].norm)
        assertEquals(0.75f, loaded[0].usage, 0.0001f)
        assertEquals(false, loaded[0].isWork)
        assertEquals(false, loaded[0].paused)

        assertEquals("Telegram", loaded[1].label)
        assertEquals(emptyList<String>(), loaded[1].altLabels)
        assertEquals(0, loaded[1].altSearchLabels.size)
        assertEquals(0.25f, loaded[1].usage, 0.0001f)
        assertEquals(true, loaded[1].isWork)
        assertEquals(true, loaded[1].paused)
    }

    @Test fun readsLegacyV2CacheWithoutAltLabels() {
        val bytes = ByteArrayOutputStream().also { baos ->
            val out = DataOutputStream(baos)
            out.writeInt(0x514C5831) // MAGIC "QLX1"
            out.writeShort(2) // v2
            out.writeShort(1) // count
            out.writeLong(0L)
            out.writeUTF("com.example.calc")
            out.writeUTF("Main")
            out.writeUTF("Калькулятор")
            out.writeByte(0)
            out.writeFloat(0.5f)
        }.toByteArray()

        val loaded = IndexStore.readFrom(DataInputStream(ByteArrayInputStream(bytes)))
        assertNotNull(loaded)
        assertEquals(1, loaded!!.size)
        assertEquals("Калькулятор", loaded[0].label)
        assertEquals(emptyList<String>(), loaded[0].altLabels)
        assertEquals(0.5f, loaded[0].usage, 0.0001f)
    }

    @Test fun signatureChangesWhenAltLabelsChange() {
        val a = AppEntry(0L, ComponentName("com.example.calc", "Main"), "Калькулятор", false, false)
        val b = AppEntry(0L, ComponentName("com.example.calc", "Main"), "Калькулятор", false, false, listOf("Calculator"))
        assertNotEquals(a.signature(), b.signature())
    }
}
