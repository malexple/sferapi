package io.sferapi.core;

/** Encoder-only Horn fit. The resulting quaternion is quantized before any prediction is made. */
final class HornRotation {
    private static final int MAXIMUM_SAMPLES = 4096;
    private static final int QUATERNION_SCALE = 32_767;

    private HornRotation() {
    }

    static int[] fit(byte[] input, int offset, int length, int[][] coordinates) {
        if (length < 24) {
            return null;
        }
        int samples = Math.min(length - 1, MAXIMUM_SAMPLES);
        double[][] covariance = new double[3][3];
        boolean[] distinct = new boolean[SphereRouteTransform.SYMBOL_COUNT];
        for (int sample = 0; sample < samples; sample++) {
            int position = samples == 1 ? 0 : (int) ((long) sample * (length - 2) / (samples - 1));
            int source = Byte.toUnsignedInt(input[offset + position]);
            int target = Byte.toUnsignedInt(input[offset + position + 1]);
            distinct[source] = true;
            for (int row = 0; row < 3; row++) {
                for (int column = 0; column < 3; column++) {
                    covariance[row][column] += (double) coordinates[target][row] * coordinates[source][column]
                            / ((double) SphereFixedGeometry.SCALE * SphereFixedGeometry.SCALE * samples);
                }
            }
        }
        int distinctCount = 0;
        for (boolean present : distinct) {
            if (present) {
                distinctCount++;
            }
        }
        if (distinctCount < 3) {
            return null;
        }

        double sxx = covariance[0][0];
        double sxy = covariance[0][1];
        double sxz = covariance[0][2];
        double syx = covariance[1][0];
        double syy = covariance[1][1];
        double syz = covariance[1][2];
        double szx = covariance[2][0];
        double szy = covariance[2][1];
        double szz = covariance[2][2];
        double[][] matrix = {
                {sxx + syy + szz, syz - szy, szx - sxz, sxy - syx},
                {syz - szy, sxx - syy - szz, sxy + syx, szx + sxz},
                {szx - sxz, sxy + syx, -sxx + syy - szz, syz + szy},
                {sxy - syx, szx + sxz, syz + szy, -sxx - syy + szz}
        };
        double[] quaternion = principalEigenvector(matrix);
        // This Horn matrix uses q*·v·q, while the fixed-point predictor applies q·v·q*.
        for (int index = 1; index < 4; index++) {
            quaternion[index] = -quaternion[index];
        }
        if (quaternion[0] < 0) {
            for (int index = 0; index < 4; index++) {
                quaternion[index] = -quaternion[index];
            }
        }
        int[] quantized = new int[4];
        long squaredNorm = 0;
        for (int index = 0; index < 4; index++) {
            quantized[index] = (int) Math.max(-QUATERNION_SCALE,
                    Math.min(QUATERNION_SCALE, Math.round(quaternion[index] * QUATERNION_SCALE)));
            squaredNorm += (long) quantized[index] * quantized[index];
        }
        return squaredNorm == 0 ? null : quantized;
    }

    private static double[] principalEigenvector(double[][] matrix) {
        double[][] vectors = new double[4][4];
        for (int index = 0; index < 4; index++) {
            vectors[index][index] = 1.0;
        }
        for (int iteration = 0; iteration < 64; iteration++) {
            int p = 0;
            int q = 1;
            double largest = Math.abs(matrix[p][q]);
            for (int row = 0; row < 4; row++) {
                for (int column = row + 1; column < 4; column++) {
                    double value = Math.abs(matrix[row][column]);
                    if (value > largest) {
                        largest = value;
                        p = row;
                        q = column;
                    }
                }
            }
            if (largest < 1.0e-15) {
                break;
            }
            double app = matrix[p][p];
            double aqq = matrix[q][q];
            double apq = matrix[p][q];
            double theta = (aqq - app) / (2.0 * apq);
            double tangent = (theta >= 0.0 ? 1.0 : -1.0)
                    / (Math.abs(theta) + Math.sqrt(1.0 + theta * theta));
            double cosine = 1.0 / Math.sqrt(1.0 + tangent * tangent);
            double sine = tangent * cosine;

            for (int index = 0; index < 4; index++) {
                if (index == p || index == q) {
                    continue;
                }
                double aip = matrix[index][p];
                double aiq = matrix[index][q];
                matrix[index][p] = matrix[p][index] = cosine * aip - sine * aiq;
                matrix[index][q] = matrix[q][index] = sine * aip + cosine * aiq;
            }
            matrix[p][p] = app - tangent * apq;
            matrix[q][q] = aqq + tangent * apq;
            matrix[p][q] = matrix[q][p] = 0.0;
            for (int row = 0; row < 4; row++) {
                double vip = vectors[row][p];
                double viq = vectors[row][q];
                vectors[row][p] = cosine * vip - sine * viq;
                vectors[row][q] = sine * vip + cosine * viq;
            }
        }

        int principal = 0;
        for (int index = 1; index < 4; index++) {
            if (matrix[index][index] > matrix[principal][principal]) {
                principal = index;
            }
        }
        double[] result = new double[4];
        double norm = 0.0;
        for (int row = 0; row < 4; row++) {
            result[row] = vectors[row][principal];
            norm += result[row] * result[row];
        }
        norm = Math.sqrt(norm);
        for (int index = 0; index < 4; index++) {
            result[index] /= norm;
        }
        return result;
    }
}
