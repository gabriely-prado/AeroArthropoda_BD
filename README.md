# CSI602 - AeroArthropoda_BD

Trabalho prático da disciplina de **Banco de Dados** realizada no período 2026/2.

### 👥 **Integrantes**
* Gabriely Prado Santos - 25.2.8032
* Guilherme Ferreira Pimentel - 25.2.8017

### 📋 Sobre o sistema AeroArthropoda.

O sistema de aeroporto foca em retratar o gerenciamento operacional projetado para controlar o transporte de formigas por meio de aviões de papel, o voo deve ser composto por uma tripulação de pilotos, aeromoças que são insetos voadores como besouros, gafanhotos, libélula, joaninha. 

A principal regra de negócio do sistema é conseguir manter a ***harmonia do aeroporto***. Antes de cada embarque é realizada uma verificação sobre as **rivalidades** cadastradas, com objetivo de evitar que espécies rivais viajem no mesmo voo prevenindo conflitos entre passageiras.

### 📃 Regras de negócio

* <b> RN1 </b> - Nenhum passageiro pode embarcar em um voo se sua espécie for rival de alguma espécie que já está a bordo.
* <b> RN2 </b> - Cada par de espécies rivais é registrado uma única vez.
* <b> RN3 </b> - Toda formiga deve pertencer a uma espécie da categoria ‘Formiga’.
* <b> RN4 </b> - Todo tripulante deve pertencer a uma categoria “Tripulante”.
* <b> RN5 </b> - Tripulantes que possuírem licença vencida na data do voo não podem ser escalados.
* <b> RN6 </b> - Um voo só pode estar como “Agendado” se houver, pelo menos, um piloto escalado nele.
* <b> RN7 </b> - Aviões que estão em manutenção não podem ser escalados para  voo.
* <b> RN8 </b> - O número de passageiros escalados não pode ultrapassar a capacidade limite de passageiros do avião.
* <b> RN9 </b> - A origem e o destino de um voo devem ser cômodos diferentes.
* <b> RN10 </b> - Uma formiga não pode estar em dois voos ao mesmo tempo e ao mesmo horário.
* <b> RN11 </b> - Duas formigas não podem ocupar o mesmo assento em um mesmo voo.

### 💾 O que sistema deve ser armazenado
* As espécies de insetos frequentam o aeroporto, incluindo a identificação de quais delas são formigas ou quais delas possuem asas, além do registro da rivalidade entre as espécies.
* As formigas, passageiras do voo, com o seu tamanho, tipo, espécie e foto.
* A tripulação, composta pelos outros insetos, suas funções, a validade de suas licenças e foto.
* Os aviões de papel com a sua capacidade, modelo e status do avião.
* O voo deve conter avião, cômodo de destino e o cômodo de destino, data da partida, distância percorrida e status 
* As bagagens que são levadas pelas formigas em cada voo.

### ⚙️ Funcionalidades 

 Cadastro, listagem, atualização e remoção (CRUD) de:
  * ✈️ Aviões de Papel;
  * 🐝 Tripulantes (espécies com asa);
  * 🐜 Formigas (clientes/passageiros);
  * 🛫 Voos e escala de tripulação;
  * 🎫 Embarque (manifesto de passageiros);
  * 🧳 Bagagens das passageiras;
  * ⚔️ Rivalidades entre espécies de formigas;
      * ✅ Validação de regras de negócio (RN1 a RN10), incluindo bloqueio por rivalidade a bordo, licença vencida, conflito de horário, capacidade máxima do avião e status de manutenção.

### 🛠️ Tecnologias Utilizadas: 

* <b> Java </b> (Swing para interface gráfica).
* <b> SGBD PostgreSQL </b>.
* <b> JDBC </b> (driver do PostgreSQL para conexão com o banco).

###  📁 Estrutura

```text
AeroArthropoda/
├──  SistemaAeroFormigaXP.java   # Interface gráfica, CRUD e regras de negócio
├──  Conexao.java                # Conexão com o banco de dados PostgreSQL
├──  imagens/                    # Fotos das espécies (Tripulantes e Formigas)
├──  aeroporto_BD1_.sql          # Scripts 
└──  DER/                        # Modelo Entidade Relacionamento e Mapeamento Lógico

```
### ⚙️ Como Executar o Projeto
 **Banco de Dados:**
   * Crie um banco de dados no PostgreSQL.
   * Execute o script .sql disponível na pasta do projeto para criar as tabelas e popular os dados iniciais.
     
 **Conexão:**
   * No arquivo Conexao.java, ajuste a URL do banco, o *usuário* e a *senha* conforme a configuração do seu PostgreSQL local.
     
 **Execução:**
   * Certifique-se de que o driver JDBC do PostgreSQL está adicionado a pasta do projeto.
   * Compile e execute a classe SistemaAeroFormigaXP.java no VS Code (ou outra IDE Java).

### 🎥 Vídeo de Apresentação 
  * https://youtu.be/of6pmWrQmtw















