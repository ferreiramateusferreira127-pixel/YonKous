# YonKous — projeto do plugin

Este projeto usa Gradle, Java 25 e Paper API. O workflow do GitHub Actions compila o plugin e publica o JAR como artefato.

## Compilação
O GitHub Actions executa automaticamente ao enviar alterações para `main`, ou manualmente em Actions → Build YonKous plugin → Run workflow.

## Atenção sobre o estágio atual
Esta é uma primeira base de desenvolvimento, não uma versão pronta para instalar no servidor. O sistema de tesouros com geração mundial e baús raros, chuva real de itens/evento e persistência completa de clãs/administradores ainda precisam ser implementados e testados. Não substitua o plugin atual por este JAR até concluir os testes.

## Comandos previstos
`/saldo`, `/pagar`, `/mc`, `/clas`, `/loja`, `/add_adm`, `/disfarca`, `/ban`, `/expul`, `/suporte`, `/abuse`, `/terminar`, `/tesouro`.
