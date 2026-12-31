package br.com.jdbcpp.processor.dto.result;

public record BuilderStrategyInfo(
        String factoryMethod,
        String setterPrefix,
        String setterSuffix,
        String terminalMethod,
        boolean factoryHasTypeParameters
) {

    public BuilderStrategyInfo(final String factoryMethod,
                               final String setterPrefix,
                               final String setterSuffix,
                               final String terminalMethod) {
        this(factoryMethod, setterPrefix, setterSuffix, terminalMethod, false);
    }

    public BuilderStrategyInfo withFactoryHasTypeParameters(final boolean value) {
        return new BuilderStrategyInfo(factoryMethod, setterPrefix, setterSuffix, terminalMethod, value);
    }

}
