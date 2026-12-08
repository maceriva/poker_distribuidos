# Texas Hold'em: póker cliente-servidor con bots

- Trabajo de Sistemas Distribuidos.
- Autor: Manuel Cerivatov.
- Para 2-4 jugadores en Java: sockets, hilos y Swing.

## Cómo jugar
- **Contra bots:** abrir el ejecutable Poker.jar, elegir "Jugar contra la máquina" y 1-3 bots.
- **En red:** abrir el ejecutable Servidor.bat en un PC y Poker.jar en cada jugador con "Jugar en local" y poner la IP del servidor
o "localhost" si vas a jugar con varias ventanas en un mismo PC.

## Reglas
- 1000 fichas por jugador, ciegas 10/20, 40 segundos por turno.
- Pasar, igualar, subir con la barra (min, 20 y all-in de tope) o retirarse.
- Una subida por fase; botes laterales en los all-in; sin fichas = eliminado.

## Estructura
- 'modelo': Carta, Baraja, Evaluador de Manos y EstadoMesa (lo que se envía a cada jugador).
- 'servidor': Servidor (pool de hilos + reloj), AtenderJugador y Mesa (la lógica y los métodos sincronizados).
- 'cliente': ClienteGUI, VentanaPoker, Panel de la mesa, Bot y Cliente (consola).

## Protocolo/interacción
- Cliente -> servidor: 'EMPEZAR', 'PASAR', 'SUBIR n', 'ALLIN', 'RETIRARSE'.
- Servidor -> cliente: un 'EstadoMesa' por jugador, en el que solo ve sus propias cartas.

Para poder ejecutar los ejecutables y poder jugar se tiene que tener instalado en el PC Java 17 o posterior.
