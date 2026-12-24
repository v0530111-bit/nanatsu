# Crônicas de Aldoria: arquitetura e roteiro

RPG de ação original para Minecraft 1.20.1 (Forge 47.x, Java 17).

## Por que Forge
Tem capabilities, eventos e rede maduros para 1.20.1. NeoForge só vale a pena se o alvo passar a ser 1.20.4 ou mais novo.

## Camadas
| Pacote | Conteúdo | Depende de Minecraft? |
|---|---|---|
| `core` | regras: raças, atributos, XP, energia, recargas, fórmulas | não (testável isoladamente) |
| `forge` | persistência, eventos, comandos, efeitos | sim |
| `forge.combat`, `forge.entity`, `forge.world` | etapas 7 a 10 | sim |
| `forge.client` | HUD, teclas, renderização, animações | sim (só cliente) |
| `forge.net` | pacotes (intenções do cliente, sincronização) | sim |

Regra: o servidor decide tudo (dano, custo, recarga). O cliente só pede e desenha.

## Decisões técnicas
- Dados do jogador: capability salva em NBT, copiada na morte e na troca de dimensão.
- Poderes (etapa 6): registro próprio; cada poder define custo, recarga, evolução e efeito. Números em datapack (JSON).
- Modelos e animações: GeckoLib 4 (modelos feitos no Blockbench).
- Efeitos grandes: renderizadores e shaders próprios para feixes, auras e ondas, além de partículas.
- Mundo: jigsaw e datapacks (biomas, estruturas). TerraBlender para compatibilidade de biomas.
- Compatibilidade: modificadores de atributo com UUID próprio, eventos em vez de mixins sempre que possível.
- Desempenho: lógica de jogador a cada 20 ticks, IA por objetivos, limite de partículas configurável.

## Elenco original (proposta)
| Herói | Raça | Mecânica central |
|---|---|---|
| Isaura, ferreira de runas | Humana | grava runas na arma e troca o efeito em combate |
| Tobias, sineiro errante | Humano | ondas sonoras que marcam e depois detonam alvos |
| Nayeli, tecelã de marés | Celestial | fios d'água que puxam e prendem |
| Borun, guardião do sino | Gigante | escudo-torre que acumula impacto |
| Sefa, cartógrafa | Vampira | marca o terreno e salta entre marcas |
| Liri, apicultora | Fada | comanda enxames que mudam de formação |
| Vharok, juiz exilado | Demônio | contratos: aceita uma restrição em troca de poder |

Chefes: os Regentes do Eclipse, com 3 fases cada.

## Roteiro
| # | Etapa | Estado |
|---|---|---|
| 1 | Arquitetura | feito |
| 2-3 | Ambiente e estrutura | compila no GitHub Actions |
| 4 | Raças (passivas e 1 habilidade ativa) | compila; falta testar em jogo; transformações pendentes |
| 5 | Atributos, níveis, XP, poder de combate | compila; falta testar em jogo |
| 6 | Sistema de poderes e evolução | 18 poderes, evolução e despertar |
| 7 | Combate | esquiva e números de dano; combos, bloqueio, contra-ataque e carregados pendentes |
| 8 | Heróis e NPCs (IA, classes, equipamentos) | pendente |
| 9 | Inimigos e chefes | pendente |
| 10 | Mundo, estruturas, missões, conquistas | pendente |
| 11 | Interface (HUD e telas) | menu e HUD |
| 12 | Modelos, texturas, animações, VFX, sons | pendente |
| 13 | Testes em jogo e otimização | pendente |
| 14 | Compilação final | pendente |

## Limitações reais
- Modelos, texturas e animações de alta qualidade exigem iteração visual no Blockbench. Posso gerar versões iniciais por código; acabamento profissional pede um artista.
- Equilíbrio e "sensação" de combate só se ajustam jogando.
