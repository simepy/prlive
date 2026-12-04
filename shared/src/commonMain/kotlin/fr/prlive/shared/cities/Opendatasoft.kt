package fr.prlive.shared.cities

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import kotlinx.serialization.json.JsonObject

/** Records of a dataset on an Opendatasoft portal (at most 100). */
internal suspend fun HttpClient.odsRecords(portal: String, dataset: String, where: String? = null): List<JsonObject> =
    get("$portal/api/explore/v2.1/catalog/datasets/$dataset/records") {
        parameter("limit", 100)
        if (where != null) parameter("where", where)
    }.body<JsonObject>()["results"].objects()
