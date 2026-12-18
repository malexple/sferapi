package io.sferapi.core;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SphereFormulaAr2Test {
    @Test
    void exactFixedPointRecurrenceUsesAr2AndStaysTiny() throws Exception {
        byte[] input = recurrence(65_536, 12_288, 2048, 819);

        byte[] first = SphereFormulaCodec.compress(input, 0);
        byte[] second = SphereFormulaCodec.compress(input, 0);
        FormulaAnalysis analysis = SparCodec.analyzeFormula(input, 0);

        assertArrayEquals(first, second);
        assertArrayEquals(input, SphereFormulaCodec.decompress(first, 0, input.length));
        assertEquals(11, analysis.blocks().getFirst().familyId());
        assertEquals("ar2", analysis.blocks().getFirst().family());
        assertTrue(analysis.archiveBytes() < 100, "archive was " + analysis.archiveBytes() + " bytes");
    }

    @Test
    void harmonicFitCanRepresentCoefficientsNearTwo() {
        byte[] input = new byte[4096];
        for (int index = 0; index < input.length; index++) {
            input[index] = (byte) Math.round(127 + 100 * Math.sin(index / 80.0));
        }

        int[] harmonic = Ar2Fit.fitHarmonic(input, 0, input.length);

        assertTrue(harmonic[0] > 32_000);
        assertEquals(-16_384, harmonic[1]);
    }

    @Test
    void legacyShortBiasFamilyStillDecodes() throws Exception {
        int a1 = 12_288;
        int a2 = 2048;
        int bias = 819;
        byte[] input = recurrence(4096, a1, a2, bias);
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        DataOutputStream output = new DataOutputStream(bytes);
        writeVarInt(output, 1);
        writeVarInt(output, input.length);
        output.writeByte(10);
        output.writeShort(a1);
        output.writeShort(a2);
        output.writeShort(bias);
        output.writeByte(Byte.toUnsignedInt(input[0]));
        output.writeByte(Byte.toUnsignedInt(input[1]));
        output.writeByte(0);

        assertArrayEquals(input, SphereFormulaCodec.decompress(bytes.toByteArray(), 0, input.length));
    }

    @Test
    void noisySineStillRoundTripsRegardlessOfMdlWinner() throws Exception {
        Random random = new Random(33);
        byte[] input = new byte[70_001];
        for (int index = 0; index < input.length; index++) {
            input[index] = (byte) (Math.round(127 + 100 * Math.sin(index / 80.0)) + random.nextInt(3) - 1);
        }

        byte[] encoded = SphereFormulaCodec.compress(input, 0);

        assertArrayEquals(input, SphereFormulaCodec.decompress(encoded, 0, input.length));
    }

    private static void writeVarInt(DataOutputStream output, int value) throws IOException {
        int remaining = value;
        while ((remaining & ~0x7F) != 0) {
            output.writeByte((remaining & 0x7F) | 0x80);
            remaining >>>= 7;
        }
        output.writeByte(remaining);
    }

    private static byte[] recurrence(int length, int a1, int a2, int bias) {
        byte[] result = new byte[length];
        result[0] = 31;
        result[1] = 117;
        for (int position = 2; position < length; position++) {
            long value = (long) a1 * Byte.toUnsignedInt(result[position - 1])
                    + (long) a2 * Byte.toUnsignedInt(result[position - 2]) + bias;
            result[position] = (byte) (SphereFixedGeometry.roundShift(value, 14) & 0xFF);
        }
        return result;
    }
}
