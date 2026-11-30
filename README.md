# Prontuário eletrônico (MVP) — Projeto de Programação

Serviço REST em Java 17 + Spring Boot (`api/`). O cliente Swing (`desktop/`) virá na próxima etapa.
**Todos os dados são fictícios.** Alertas são triagem simulada: não diagnosticam nem prescrevem.

## Executar (sem Docker: H2 em memória + 20 pacientes e 100 leituras fictícias)
```
cd api
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```
## Executar com PostgreSQL
```
docker compose up -d
export CRYPTO_KEY=$(openssl rand -base64 32)
cd api && mvn spring-boot:run
```
## Testes
```
cd api && mvn test
```
## Usuários de desenvolvimento (senha padrão `senha123`, HTTP Basic)
| login | perfil | pode |
|---|---|---|
| recepcao | RECEPCAO | cadastrar paciente, registrar sinais, ver alertas |
| medico | MEDICO | prontuário completo, notas decifradas, registrar exames/receitas/atendimentos, sinais, alertas |
| paciente | PACIENTE | ler o próprio histórico (exames e atendimentos, sem notas) |

## Exemplos
```
curl -u recepcao:senha123 -H 'Content-Type: application/json' \
  -d '{"nome":"Maria Ficticia","dataNascimento":"1985-03-02"}' localhost:8080/pacientes
curl -u recepcao:senha123 -H 'Content-Type: application/json' \
  -d '{"saturacaoO2":85}' localhost:8080/pacientes/1/sinais
curl -u medico:senha123 localhost:8080/alertas
```
## Regras de alerta (valores didáticos; unidades: bpm, %, °C)
- LIMITES_VITAIS: FC > 120 ou < 50 → MEDIA; SpO2 < 92 → MEDIA, < 90 → ALTA; Temp ≥ 38,0 → MEDIA, ≥ 39,5 → ALTA
- FEBRE_COM_TAQUICARDIA: Temp ≥ 38,0 e FC > 100 → ALTA
