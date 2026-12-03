package utils;


import cern.jet.random.Exponential;
import cern.jet.random.Gamma;
import cern.jet.random.Normal;
import cern.jet.random.Uniform;
import cern.jet.random.engine.MersenneTwister;
import cern.jet.random.engine.RandomEngine;
import engine.exception.ProcessValidationException;
import model.xsd.DistributionInfo;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;

public class RandomGenerator {
    public static final int DEFAULT_SEED = 12345;

    private RandomEngine engine;
    private Normal normal;
    private Uniform uniform;
    private Exponential exponential;
    private Gamma gamma;

    public RandomGenerator() {
        this(DEFAULT_SEED);
    }

    public RandomGenerator(int seed) {
        this.engine = new MersenneTwister(seed);
    }

    private void logSeed(int seed) {
        File f = new File("output/lastseed.txt");

        try {
            FileWriter fw = new FileWriter(f);
            fw.write(seed + "");
            fw.close();
        } catch (IOException var5) {
            var5.printStackTrace();
        }

    }

    public double normal(double mean, double stdDev) {
        if (this.normal == null) {
            this.normal = new Normal(0.0D, 0.0D, this.engine);
        }

        return this.normal.nextDouble(mean, stdDev);
    }

    public double exponential(double lambda) {
        if (this.exponential == null) {
            this.exponential = new Exponential(0.0D, this.engine);
        }

        return this.exponential.nextDouble(lambda);
    }

    public double uniform(double min, double max) {
        if (this.uniform == null) {
            this.uniform = new Uniform(this.engine);
        }

        return this.uniform.nextDoubleFromTo(min, max);
    }

    public double lognormal(Double mean, Double variance) {
        double z = this.normal(0.0D, 1.0D);
        Double msq = mean * mean;
        double a = Math.log(msq / Math.sqrt(variance + msq));
        double b = Math.sqrt(Math.log(1.0D + variance / msq));
        return Math.exp(a + b * z);
    }

    public double triangular(Double mode, Double minA, Double maxB) {
        double u = this.uniform(0.0D, 0.999999999D);
        double fc = (mode - minA) / (maxB - minA);
        return u < fc ? minA + Math.sqrt(u * (maxB - minA) * (mode - minA)) : maxB - Math.sqrt((1.0D - u) * (maxB - minA) * (maxB - mode));
    }

    public double gamma(Double mean, Double variance) {
        if (this.gamma == null) {
            this.gamma = new Gamma(1.0D, 1.0D, this.engine);
        }

        double alpha = mean * mean / variance;
        double lambda = 1.0D / (variance / mean);
        return this.gamma.nextDouble(alpha, lambda);
    }

    private double timeUnitMultiplier(String timeUnit) throws ProcessValidationException {
        if (timeUnit == null || timeUnit.trim().isEmpty()) {
            return 1.0D;
        }

        switch(timeUnit.trim().toLowerCase()) {
            case "s":
            case "sec":
            case "second":
            case "seconds":
                return 1.0D;
            case "min":
            case "minute":
            case "minutes":
                return 60.0D;
            case "h":
            case "hour":
            case "hours":
                return 3600.0D;
            case "d":
            case "day":
            case "days":
                return 86400.0D;
            default:
                throw new ProcessValidationException("Unsupported time unit for distribution: " + timeUnit);
        }
    }

    private Double normalize(Double value, DistributionInfo di) throws ProcessValidationException {
        if (value == null || value.isNaN()) {
            return value;
        }

        return value * this.timeUnitMultiplier(di.getTimeUnit());
    }

    public double fromDistributionInfo(DistributionInfo di) throws ProcessValidationException {
        if (di == null) {
            return 0.0D;
        } else {
            Double mean = this.normalize(di.getMean(), di);
            Double arg1 = this.normalize(di.getArg1(), di);
            Double arg2 = this.normalize(di.getArg2(), di);
            switch(di.getType()) {
                case FIXED:
                    if (mean != null && !mean.isNaN()) {
                        return mean;
                    }

                    throw new ProcessValidationException("Mean parameter is required for fixed distribution");
                case NORMAL:
                    if (mean != null && !mean.isNaN() && arg1 != null && !arg1.isNaN()) {
                        return this.normal(mean, arg1);
                    }

                    throw new ProcessValidationException("Mean and standard deviation parameters are required for normal distribution");
                case EXPONENTIAL:
                    if (arg1 != null && !arg1.isNaN() && arg1 != 0.0D) {
                        return this.exponential(1.0D / arg1);
                    }

                    return 0.0D;
                default:
                    throw new ProcessValidationException("Unsupported distribution type: " + di.getType() + ". Only FIXED, NORMAL, and EXPONENTIAL are supported.");
            }
        }
    }

    public double random() {
        return this.uniform(0.0D, 1.0D);
    }

}
