package weatherapp.core

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

/** Stores a value as text. Reading text that [parse] rejects throws its exception. */
internal abstract class TextSerializer<T : Any>(name: String, private val parse: (String) -> T) : KSerializer<T> {
    override val descriptor = PrimitiveSerialDescriptor("weatherapp.$name", PrimitiveKind.STRING)
    override fun serialize(encoder: Encoder, value: T) = encoder.encodeString(value.toString())
    override fun deserialize(decoder: Decoder): T = parse(decoder.decodeString())
}

internal object InstantSerializer : TextSerializer<Instant>("Instant", Instant::parse)
internal object LocalDateSerializer : TextSerializer<LocalDate>("LocalDate", LocalDate::parse)
internal object ZoneIdSerializer : TextSerializer<ZoneId>("ZoneId", ZoneId::of)
