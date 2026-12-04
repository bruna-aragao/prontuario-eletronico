/**
 * Integração com fontes externas de dados.
 *
 * <p>{@link com.health.prontuario.integration.FonteLeituras} é o contrato de uma fonte de leituras
 * de sinais vitais (um monitor de beira de leito, por exemplo). No MVP a única implementação é
 * {@link com.health.prontuario.integration.MonitorSimulado}, que gera leituras fictícias
 * reprodutíveis (semente fixa) e alimenta o perfil {@code dev}. Um monitor real seria outra
 * implementação da mesma interface, sem mudar {@code SinalService} nem as regras de alerta.
 */
package com.health.prontuario.integration;
