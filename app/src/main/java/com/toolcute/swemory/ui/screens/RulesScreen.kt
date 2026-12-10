package com.toolcute.swemory.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.toolcute.swemory.ui.components.AccentButton
import com.toolcute.swemory.ui.components.IconCircleButton
import com.toolcute.swemory.ui.icons.SwemoryIcons
import com.toolcute.swemory.ui.theme.LocalSwemory
import com.toolcute.swemory.util.ShareHelper

private val rulesSections = listOf(
    "1. Общие положения" to
        "Настоящие Правила и Пользовательское соглашение (далее — Правила) регулируют использование приложения Swemory (Sweet Memory). Регистрируясь, входя в аккаунт или используя приложение, вы подтверждаете, что ознакомились с Правилами и принимаете их. Если вы не согласны с Правилами, пожалуйста, не используйте публичные функции приложения.\n\n" +
        "Правила действуют для всех пользователей: гостей, обычных пользователей, модераторов и разработчика. Русская версия Правил является основной.",
    "2. Возраст и аккаунт" to
        "Приложение не предназначено для детей младше 13 лет. Если вам меньше 18 лет, используйте приложение с согласия родителя или законного представителя.\n\n" +
        "Вы отвечаете за сохранность пароля и действия, совершённые под вашим аккаунтом. Не передавайте аккаунт третьим лицам. Один пользователь может создать ограниченное число аккаунтов на устройстве. Запрещено создавать аккаунты для обхода блокировок, фарма наград или массовой рассылки.",
    "3. Пользовательский контент" to
        "Вы сохраняете права на свои фотографии, описания и комментарии. Публикуя контент в Memory List, вы разрешаете Swemory показывать его другим пользователям внутри приложения и хранить технические копии, необходимые для работы сервиса.\n\n" +
        "Вы отвечаете за то, что публикуемый контент не нарушает закон, права третьих лиц, авторские права и права на изображение. Не публикуйте чужие фотографии без разрешения. Не выдавайте себя за другого человека.",
    "4. Запрещённый контент и поведение" to
        "Запрещено публиковать и распространять:\n" +
        "• материалы, нарушающие законодательство Российской Федерации и страны вашего пребывания;\n" +
        "• призывы к насилию, терроризму, экстремизму, разжигание ненависти по признаку национальности, религии, пола, ориентации, языка или происхождения;\n" +
        "• радикальную пропаганду, оправдание терроризма и насильственного свержения власти;\n" +
        "• детскую сексуализированную информацию, изображения несовершеннолетних в сексуальном контексте;\n" +
        "• угрозы, травлю, преследование, доксинг и публикацию личных данных без согласия;\n" +
        "• мошенничество, спам, накрутку, вредоносные ссылки и схемы заработка;\n" +
        "• наркотики, оружие и иные материалы, оборот которых ограничен законом;\n" +
        "• контент, нарушающий авторские права, товарные знаки и права на изображение.\n\n" +
        "Степень допустимости спорного контента определяется модерацией платформы. Модерация вправе запросить контекст, ограничить видимость или удалить материал.",
    "5. Политические темы" to
        "Политические темы обсуждать разрешено. Допускаются мнения, критика, satire, обсуждение новостей и общественных процессов, если они не переходят в радикальную пропаганду.\n\n" +
        "Под радикальной пропагандой понимаются призывы к насилию, вооружённому противостоянию, уничтожению людей или групп, оправдание терроризма и экстремизма, а также систематическое распространение материалов, направленных на разжигание вражды. Это понятие является расширенным и оценивается модерацией платформы в каждом конкретном случае с учётом контекста. Решение модерации может быть обжаловано через жалобу в приложении.",
    "6. Модерация и удаление контента" to
        "Модерация вправе удалять или скрывать публикации из Memory List, которые не несут смысла и/или публикуются ради накрутки: полностью чёрные экраны, случайный визуальный мусор, дубли, флуд, бессмысленные наборы символов, а также материалы, нарушающие настоящие Правила.\n\n" +
        "Модерация также вправе ограничивать комментарии, реакции и доступ к публичным функциям при систематических нарушениях. По возможности пользователь получает уведомление о причине. Решения по спорным и пограничным материалам принимаются на усмотрение модерации платформы; злоупотребление правом модерации не допускается.",
    "7. Жалобы и обжалование" to
        "В приложении есть кнопка жалобы на публикацию и комментарий. Жалоба рассматривается модерацией; срок рассмотрения зависит от объёма обращений. Мы можем запросить дополнительные сведения, если это необходимо для проверки.\n\n" +
        "Если вы считаете решение модерации ошибочным, отправьте повторную жалобу с пояснением. Не создавайте новые аккаунты для обхода ограничений — это может привести к блокировке устройства или всех связанных аккаунтов.",
    "8. Данные и приватность" to
        "Фотографии Pantry и локальные воспоминания по умолчанию хранятся на вашем устройстве. При публикации в Memory List фотография и описание загружаются на сервер Swemory, чтобы другие пользователи могли их видеть. Вы можете удалить публикацию; она исчезнет из ленты.\n\n" +
        "Для входа используются @ID, имя и bcrypt-хеш пароля. Мы не храним пароль в открытом виде. Музыка профиля не загружается на серверы Swemory: сохраняются только название, исполнитель, обложка и ссылка на трек. 30-секундные превью предоставляются Deezer и Apple Music, открытые треки — ccMixter; воспроизведение идёт напрямую с серверов этих сервисов.\n\n" +
        "Мы можем хранить технические журналы, необходимые для безопасности и работы сервиса. Мы не продаём персональные данные третьим лицам.",
    "9. Интеллектуальная собственность" to
        "Название Swemory, оформление, иконки и код принадлежат разработчику. Пользовательский контент принадлежит его авторам. Музыкальные треки распространяются на условиях лицензий Creative Commons, указанных в карточке трека; соблюдайте условия лицензии при использовании.",
    "10. Ограничение ответственности" to
        "Приложение предоставляется «как есть». Мы стремимся к стабильной работе, но не гарантируем бесперебойный доступ, сохранность данных на устройстве пользователя и отсутствие ошибок. Делайте резервные копии важных фотографий.\n\n" +
        "Мы не отвечаем за действия пользователей, за содержание внешних сайтов и музыкальных библиотек, а также за последствия использования материалов, опубликованных другими пользователями.",
    "11. Изменения Правил" to
        "Мы можем обновлять Правила при изменении функций приложения или требований законодательства. Актуальная версия всегда доступна в настройках приложения. Продолжение использования после обновления означает согласие с новой редакцией.",
    "12. Обратная связь" to
        "По вопросам модерации, жалоб и работы приложения используйте кнопку жалобы в приложении или официальный репозиторий Swemory на GitHub (toolcute/Swemory). Мы постараемся ответить и разобраться.",
)

@Composable
fun RulesScreen(onBack: () -> Unit) {
    val palette = LocalSwemory.current
    val context = LocalContext.current
    Column(
        Modifier
            .fillMaxSize()
            .background(palette.bg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
            IconCircleButton(SwemoryIcons.ArrowBack, "Назад", onClick = onBack)
            Spacer(Modifier.size(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Правила", color = palette.text, style = MaterialTheme.typography.displayMedium)
                Text("Пользовательское соглашение · Swemory 1.9", color = palette.muted, style = MaterialTheme.typography.bodyMedium)
            }
        }
        RulesContent(
            modifier = Modifier.weight(1f),
            onOpenLink = { ShareHelper.openUrl(context, "https://github.com/toolcute/Swemory") },
            showAcceptButton = false,
            onAccept = {},
        )
    }
}

@Composable
fun RulesDialog(onDismiss: () -> Unit) {
    val palette = LocalSwemory.current
    val context = LocalContext.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .background(palette.bg)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp),
        ) {
            Row(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
                IconCircleButton(SwemoryIcons.ArrowBack, "Назад", onClick = onDismiss)
                Spacer(Modifier.size(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Правила", color = palette.text, style = MaterialTheme.typography.displayMedium)
                    Text("Пользовательское соглашение", color = palette.muted, style = MaterialTheme.typography.bodyMedium)
                }
            }
            RulesContent(
                modifier = Modifier.weight(1f),
                onOpenLink = { ShareHelper.openUrl(context, "https://github.com/toolcute/Swemory") },
                showAcceptButton = true,
                onAccept = onDismiss,
            )
        }
    }
}

@Composable
private fun RulesContent(
    modifier: Modifier = Modifier,
    onOpenLink: () -> Unit,
    showAcceptButton: Boolean,
    onAccept: () -> Unit,
) {
    val palette = LocalSwemory.current
    Column(
        modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 22.dp),
    ) {
        Text(
            "Редакция 1.9 · действует с 11 декабря 2026 года",
            color = palette.muted,
            fontSize = 9.sp,
            modifier = Modifier.padding(bottom = 10.dp),
        )
        rulesSections.forEach { (title, body) ->
            Text(title, color = palette.accent, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(body, color = palette.text, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(14.dp))
        }
        Text(
            "Нажимая «Принять» или создавая аккаунт, вы подтверждаете, что прочитали и принимаете Правила и Пользовательское соглашение.",
            color = palette.muted,
            fontSize = 10.sp,
        )
        Spacer(Modifier.height(12.dp))
        if (showAcceptButton) {
            AccentButton("Принять и продолжить", modifier = Modifier.fillMaxWidth(), onClick = onAccept)
            Spacer(Modifier.height(8.dp))
        }
        Text(
            "Открыть репозиторий Swemory",
            color = palette.accent,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenLink)
                .padding(vertical = 8.dp),
        )
        Box(Modifier.fillMaxWidth().height(1.dp))
    }
}
