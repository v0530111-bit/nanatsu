# Crônicas de Aldoria 0.1.0

RPG original para Minecraft 1.20.1 + Forge. Veja `docs/ARQUITETURA.md`.

## Gerar o .jar
- **GitHub (sem instalar nada):** envie o conteúdo desta pasta a um repositório. Em *Actions > build*, baixe `aldoria-jar`.
- **No seu PC:** com JDK 17 e Gradle 8.8, rode `gradle build`. O arquivo sai em `build/libs/`.

## Instalar
Instale o Forge 47.3.0 ou mais novo para 1.20.1 e copie o `.jar` para a pasta `mods`.

## Novidades 0.5.0
- Classes no nível 5 (aba Herói): Guerreiro, Mago, Guardião e Andarilho.
- Vilas no mundo. Chave do Abismo e Chave do Véu levam a dois reinos próprios.
- Animações de combate com as armas.

## Novidades 0.4.0
- Sete heróis com missões (fale com eles no castelo, na torre, no santuário e na masmorra) e diário no menu.
- Estruturas geradas em chunks novos: torre, castelo, santuário e masmorra.
- Cada raça desperta com um visual próprio; sons originais; conquistas.
- Operadores: `/aldoria heroi <nome>` e `/place feature aldoria:castelo` (torre, santuario, masmorra).

## Controles
M menu | Z, X, V poderes | G despertar (nível 10) | R esquiva

## Testar no jogo
Aperte **M** para abrir o menu (teclas 1 a 4 trocam de aba). Os comandos continuam valendo:

    /aldoria raca humano|demonio|celestial|fada|gigante|vampiro
    /aldoria status
    /aldoria poder 1|2|3
    /aldoria despertar
    /aldoria atributo forca|vitalidade|agilidade|espirito <pontos>
    /aldoria xp <valor>      (operador)
    /aldoria reiniciar       (operador)

## Estado
O build Gradle compila no GitHub Actions e as regras em `core` passam nos testes.
**Ainda não foi testado dentro do jogo.**
