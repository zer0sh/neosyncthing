package net.syncthing.android.data

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

class ConfigJsonTest {

    @Test
    fun `mergeFolderDevices keeps existing entries and their extra fields`() {
        val current = JsonArray(listOf(
            buildJsonObject {
                put("deviceID", "AAA")
                put("encryptionPassword", "secret")
            },
            buildJsonObject { put("deviceID", "BBB") }
        ))

        val merged = ConfigJson.mergeFolderDevices(current, listOf("AAA", "CCC"))

        assertEquals(2, merged.size)
        assertEquals("secret", merged[0].jsonObject["encryptionPassword"]?.jsonPrimitive?.content)
        assertEquals("CCC", merged[1].jsonObject["deviceID"]?.jsonPrimitive?.content)
    }

    @Test
    fun `mergeFolderDevices drops blanks and duplicates`() {
        val merged = ConfigJson.mergeFolderDevices(JsonArray(emptyList()), listOf("", "AAA", "AAA"))

        assertEquals(listOf("AAA"), merged.map { (it as JsonObject)["deviceID"]!!.jsonPrimitive.content })
    }

    @Test
    fun `nowIsoUtc formats RFC3339 in UTC`() {
        assertEquals("1970-01-01T00:00:00Z", ConfigJson.nowIsoUtc(Date(0)))
    }

    @Test
    fun `FolderVersioning maps unknown types to disabled`() {
        val json = FolderVersioning.toJson("bogus")

        assertEquals(JsonPrimitive(""), json["type"])
        assertTrue((json["params"] as JsonObject).isEmpty())
        assertEquals("", FolderVersioning.toModel("").type)
    }

    @Test
    fun `FolderVersioning applies preset params`() {
        val model = FolderVersioning.toModel("simple")

        assertEquals("simple", model.type)
        assertEquals("5", model.params["keep"])
    }
}
