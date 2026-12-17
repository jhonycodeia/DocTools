package com.doctools.ejercicios.catalogo.adaptador.graphql;

import graphql.GraphQLContext;
import graphql.execution.CoercedVariables;
import graphql.language.StringValue;
import graphql.language.Value;
import graphql.schema.Coercing;
import graphql.schema.CoercingParseLiteralException;
import graphql.schema.CoercingParseValueException;
import graphql.schema.CoercingSerializeException;
import graphql.schema.GraphQLScalarType;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Locale;

/** Implementa las tres fronteras de un escalar, salida, variables y literales. */
public final class EscalarFecha {
    private EscalarFecha() {}

    public static GraphQLScalarType construir() {
        return GraphQLScalarType.newScalar().name("Fecha").coercing(new Coercing<LocalDate, String>() {
            @Override
            public String serialize(Object dato, GraphQLContext contexto, Locale idioma) {
                if (dato instanceof LocalDate fecha) {
                    return fecha.toString();
                }
                throw new CoercingSerializeException("Fecha requiere un LocalDate");
            }

            @Override
            public LocalDate parseValue(Object dato, GraphQLContext contexto, Locale idioma) {
                if (dato instanceof String texto) {
                    try {
                        return convertir(texto);
                    } catch (DateTimeParseException error) {
                        throw new CoercingParseValueException("Fecha debe ser AAAA-MM-DD y existir");
                    }
                }
                throw new CoercingParseValueException("Fecha requiere un texto");
            }

            @Override
            public LocalDate parseLiteral(Value<?> dato, CoercedVariables variables,
                                          GraphQLContext contexto, Locale idioma) {
                if (dato instanceof StringValue texto) {
                    try {
                        return convertir(texto.getValue());
                    } catch (DateTimeParseException error) {
                        throw new CoercingParseLiteralException("Fecha debe ser AAAA-MM-DD y existir");
                    }
                }
                throw new CoercingParseLiteralException("Fecha requiere un literal de texto");
            }
        }).build();
    }

    private static LocalDate convertir(String texto) {
        if (!texto.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}") || texto.startsWith("0000-")) {
            throw new DateTimeParseException("Usa AAAA-MM-DD", texto, 0);
        }
        return LocalDate.parse(texto);
    }
}
