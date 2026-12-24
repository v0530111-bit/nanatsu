# Crônicas de Aldoria 0.1.0

RPG original para Minecraft 1.20.1 + Forge. Veja `docs/ARQUITETURA.md`.

## Gerar o .jar
- **GitHub (sem instalar nada):** envie o conteúdo desta pasta a um repositório. Em *Actions > build*, baixe `aldoria-jar`.
- **No seu PC:** com JDK 17 e Gradle 8.8, rode `gradle build`. O arquivo sai em `build/libs/`.

## Instalar
Instale o Forge 47.3.0 ou mais novo para 1.20.1 e copie o `.jar` para a pasta `mods`.

## Testar no jogo
    /aldoria raca humano|demonio|celestial|fada|gigante|vampiro
    /aldoria status
    /aldoria habilidade
    /aldoria atributo forca|vitalidade|agilidade|espirito <pontos>
    /aldoria xp <valor>      (operador)
    /aldoria reiniciar       (operador)

## Estado
As regras em `core` foram compiladas e testadas. A camada `forge` e o build Gradle
**ainda não foram compilados nem testados em jogo**.
