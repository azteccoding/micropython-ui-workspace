package dev.mpytester.terminal;

import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;

/**
 * Decodes a UTF-8 byte stream that arrives in arbitrary chunks.
 *
 * <p>A multi-byte character (for instance {@code ñ}) can be split between two serial reads;
 * the incomplete bytes are kept until the rest arrives instead of being decoded as garbage.
 */
public final class Utf8StreamDecoder {

    private final CharsetDecoder decoder = StandardCharsets.UTF_8.newDecoder()
            .onMalformedInput(CodingErrorAction.REPLACE)
            .onUnmappableCharacter(CodingErrorAction.REPLACE);
    private byte[] pending = new byte[0];

    /** Decodes the next chunk, returning every character that is complete so far. */
    public String decode(byte[] chunk) {
        ByteBuffer input = ByteBuffer.allocate(pending.length + chunk.length);
        input.put(pending).put(chunk).flip();

        CharBuffer output = CharBuffer.allocate(input.remaining() + 1);
        decoder.reset();
        decoder.decode(input, output, false); // false: more input may follow

        pending = new byte[input.remaining()];
        input.get(pending);
        return output.flip().toString();
    }
}
