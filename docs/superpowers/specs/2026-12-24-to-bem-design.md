# Tô bem: desenho da primeira versão

## Intenção
Idoso que mora sozinho toca um botão por dia. Se não tocar, a família é avisada. O filho configura; o idoso só toca.
Esta versão é um **teste com famílias conhecidas**, para medir abandono e alarme falso antes de cobrar.

## Regras aprovadas
- Um app, dois modos. O filho entra com Google, cadastra a pessoa e recebe um código. O idoso digita o código uma vez, sem senha nem e-mail.
- Tela do idoso: saudação com o nome, botão "TÔ BEM" enorme e botão de ligar para o filho.
- Tela do filho: toque de hoje com a hora, os últimos 7 dias e o horário limite, que ele escolhe.
- Lembretes no celular do idoso: 1 hora antes do limite e no limite. A família é avisada 1 hora depois do limite.
- Texto do aviso: "Maria ainda não tocou no Tô bem hoje. Ligue para ela." Nunca usar "emergência". Se tocar depois do aviso: "Maria está bem".
- Até 3 contatos por WhatsApp, mais notificação no app do filho. Sem a aprovação da Meta, só notificação.
- Pausa para viagem ou internação.
- Sem internet, o toque fica guardado, é enviado depois, e a tela mostra que ainda não foi enviado.
- O app diz que não substitui o SAMU (192).

## Fora desta versão
Cobrança, iPhone, localização, detecção de queda, publicação na loja.

## O que seria fracasso
Avisar sem motivo, deixar de avisar, ou o idoso achar que avisou quando o toque não saiu do aparelho.

## Abordagens
1. **Servidor confere (escolhida):** funciona com o celular do idoso desligado. Exige Firebase no plano Blaze (com cartão cadastrado).
2. Celular do idoso avisa sozinho: sem servidor, mas falha sem bateria ou internet, justamente o caso importante.
3. Celular do filho confere: sem custo, mas o Android atrasa tarefas em segundo plano e só o filho saberia.

## Decisões minhas, a corrigir se for o caso
- Pasta `tobem/`, independente do GymTrack; projeto Firebase próprio; Android nativo (Kotlin e Compose).
- Pacote `br.com.tobem.app`; servidor em TypeScript (Cloud Functions), região `southamerica-east1`.
- Horário limite entre 6h e 22h, para o aviso cair no mesmo dia. Padrão: 10h. Fuso guardado por pessoa.
- Sem aviso no dia do pareamento se ele ocorreu depois do primeiro lembrete daquele dia.
- Código de 6 dígitos, vale 24 horas e uma única vez; 5 erros por hora bloqueiam o aparelho por 1 hora.
- Um celular por idoso; novo código substitui o anterior. O filho pode acompanhar mais de uma pessoa.
- Contatos de WhatsApp só entram com a confirmação do filho de que a pessoa aceitou receber.
- O aviso diz "Ligue para Maria" em vez de "Ligue para ela", para servir a homens e mulheres.
