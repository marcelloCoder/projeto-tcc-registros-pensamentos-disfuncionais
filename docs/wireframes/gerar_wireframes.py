"""Regenerate code-based, low-fidelity SVG/PNG wireframes using fictional data.

Run with Python and Pillow already available in the workspace runtime.
No Android storage, accounts, network services or source code are modified.
"""
from contextlib import contextmanager
from html import escape
from pathlib import Path
from zipfile import ZipFile, ZIP_DEFLATED
import json
import math
import xml.etree.ElementTree as ET

from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parent
PROJECT = ROOT.parents[1]
VALUES = PROJECT / 'app/src/main/res/values'
STRINGS = {node.attrib['name']: ''.join(node.itertext()) for path in VALUES.glob('*.xml')
           for node in ET.parse(path).getroot().findall('string')}
DATE = '2026-10-08'
RED = '#B93838'
INK = '#222222'
MUTED = '#666666'
EMOTIONS = ['Alegria', 'Ansiedade', 'Tristeza', 'Desânimo', 'Raiva', 'Medo', 'Surpresa', 'Vergonha', 'Sono']
FONT_DIR = Path('C:/Windows/Fonts')


def font(size, bold=False, scale=1):
    path = FONT_DIR / ('arialbd.ttf' if bold else 'arial.ttf')
    if not path.exists():
        path = Path('/usr/share/fonts/truetype/dejavu') / ('DejaVuSans-Bold.ttf' if bold else 'DejaVuSans.ttf')
    return ImageFont.truetype(str(path), round(size * scale))


def s(name):
    return STRINGS[name]


class Wireframe:
    def __init__(self, stem, title, note='Tela do aplicativo · conteúdo completo e rolável', modal=False):
        self.stem, self.title, self.note = stem, title, note
        self.commands = []
        self.text_bounds = []
        self.x, self.w, self.y = 44, 392, 138
        self.background = '#EEEEEE' if modal else '#FFFFFF'

    def rect(self, x, y, w, h, fill='white', stroke='#888888', radius=12, width=1.2, at=None):
        command = ('rect', x, y, w, h, fill, stroke, radius, width)
        if at is None:
            self.commands.append(command)
        else:
            self.commands.insert(at, command)

    def line(self, points, color=INK, width=1.5):
        self.commands.append(('line', points, color, width))

    def ellipse(self, x, y, w, h, fill='white', stroke=INK, width=1.5):
        self.commands.append(('ellipse', x, y, w, h, fill, stroke, width))

    def label(self, value, x, y, size=14, bold=False, color=INK, width=None, center=False):
        face = font(size, bold)
        lines = []
        for paragraph in value.split('\n'):
            current = ''
            for word in paragraph.split():
                candidate = f'{current} {word}'.strip()
                if width and face.getlength(candidate) > width and current:
                    lines.append(current)
                    current = word
                else:
                    current = candidate
            lines.append(current)
        step = math.ceil(size * 1.4)
        for index, text in enumerate(lines):
            text_width = face.getlength(text)
            if width is not None:
                assert text_width <= width + 1, f'Overflow: {self.stem}: {text}'
            xx = x + ((width - text_width) / 2 if center and width else 0)
            yy = y + index * step
            self.commands.append(('text', text, xx, yy, size, bold, color))
            self.text_bounds.append((xx, yy, xx + text_width, yy + step, text))
        return len(lines) * step

    def text(self, value, size=14, bold=False, gap=10, color=INK, center=False):
        self.y += self.label(value, self.x, self.y, size, bold, color, self.w, center) + gap

    def heading(self, value):
        self.text(value, 18, True, 12)

    def button(self, value, strong=False, red=False, height=48):
        lines_height = self.measure(value, 14, True)
        height = max(height, lines_height + 22)
        self.rect(self.x, self.y, self.w, height, RED if red else '#E5E5E5' if strong else 'white',
                  RED if red else '#888888', 12)
        self.label(value, self.x + 12, self.y + (height - lines_height) / 2, 14, True,
                   'white' if red else INK, self.w - 24, True)
        self.y += height + 10

    def measure(self, value, size=14, bold=False):
        f = font(size, bold)
        count, line = 0, ''
        for word in value.split():
            next_line = f'{line} {word}'.strip()
            if f.getlength(next_line) > self.w - 24 and line:
                count += 1
                line = word
            else:
                line = next_line
        return (count + 1) * math.ceil(size * 1.4)

    @contextmanager
    def card(self, modal=False):
        index, start, old_x, old_w = len(self.commands), self.y, self.x, self.w
        self.x += 18
        self.w -= 36
        self.y += 18
        yield
        self.y += 8
        self.rect(old_x, start, old_w, self.y - start, 'white', '#555555' if modal else '#AAAAAA', 16, at=index)
        self.x, self.w = old_x, old_w
        self.y += 16

    def input(self, label, value='', height=78):
        self.rect(self.x, self.y, self.w, height, 'white', '#999999', 8)
        self.label(label, self.x + 12, self.y + 10, 12, False, MUTED, self.w - 24)
        if value:
            self.label(value, self.x + 12, self.y + 33, 14, False, INK, self.w - 24)
        else:
            for index, ratio in enumerate([0.80, 0.60]):
                yy = self.y + 38 + index * 14
                self.line([(self.x + 12, yy), (self.x + 12 + (self.w - 24) * ratio, yy)], '#DDDDDD', 3)
        self.y += height + 16

    def scale(self, question, hint, selected=None):
        self.text(question, 16, False, 6)
        self.text(hint, 12, False, 10, MUTED)
        for number in range(11):
            col, row = number % 5, number // 5
            xx, yy = self.x + col * 60, self.y + row * 54
            self.rect(xx, yy, 48, 46, '#D8D8D8' if number == selected else 'white',
                      INK if number == selected else '#999999', 10, 2 if number == selected else 1)
            self.label(str(number), xx, yy + 12, 16, number == selected, width=48, center=True)
        self.y += 3 * 54 + 10

    def face(self, emotion, x, y, size=64):
        k = size / 64
        def p(xx, yy):
            return (x + xx * k, y + yy * k)
        def ln(points, width=2):
            self.line([p(xx, yy) for xx, yy in points], INK, width * k)
        def arc(xx, yy, w, h, start, end):
            ln([(xx + w / 2 + w / 2 * math.cos(math.radians(angle)),
                 yy + h / 2 + h / 2 * math.sin(math.radians(angle)))
                for angle in range(start, end + 1, 10)])
        self.rect(x, y, size, size, '#F5F5F5', INK, 14 * k, 1.5)
        if emotion == 'Sono':
            arc(16, 25, 12, 7, 0, 180)
            arc(38, 25, 12, 7, 0, 180)
            self.label('zz', x + 42 * k, y + 5 * k, 9 * k, True)
        else:
            for xx in [20, 42]:
                self.ellipse(x + xx * k, y + 26 * k, 5 * k, 6 * k, INK, INK, 1)
        if emotion in ['Tristeza', 'Desânimo', 'Raiva']:
            arc(18, 40, 28, 15, 180, 360)
        elif emotion in ['Medo', 'Surpresa', 'Sono']:
            self.ellipse(x + 27 * k, y + 42 * k, 11 * k, 13 * k, 'white', INK)
        elif emotion == 'Ansiedade':
            ln([(15, 48), (20, 43), (25, 48), (30, 43), (35, 48), (40, 43), (45, 48)])
        elif emotion == 'Vergonha':
            ln([(25, 48), (39, 48)])
            for xx in [12, 17, 45, 50]:
                ln([(xx, 35), (xx - 2, 41)], 1)
        else:
            arc(17, 35, 30, 19, 0, 180)
        if emotion in ['Ansiedade', 'Tristeza', 'Medo']:
            ln([(17, 21), (27, 17)], 1.5)
            ln([(38, 17), (48, 21)], 1.5)
        if emotion == 'Raiva':
            ln([(16, 17), (29, 22)])
            ln([(37, 22), (49, 17)])

    def emotions(self, selected=None):
        self.heading(s('emotion_picker_title'))
        self.text(s('emotion_picker_hint'), 12, gap=12, color=MUTED)
        col_width = (self.w - 12) / 3
        for index, emotion in enumerate(EMOTIONS):
            col, row = index % 3, index // 3
            xx, yy = self.x + col * (col_width + 6), self.y + row * 118
            self.rect(xx, yy, col_width, 112, '#E5E5E5' if emotion == selected else 'white',
                      INK if emotion == selected else '#AAAAAA', 10, 2 if emotion == selected else 1)
            self.face(emotion, xx + (col_width - 64) / 2, yy + 8)
            self.label(emotion, xx + 3, yy + 81, 13, False, width=col_width - 6, center=True)
        self.y += 3 * 118 + 8
        if selected:
            self.text(s('emotion_selected').replace('%1$s', selected), 13, gap=14)

    def nav(self, active):
        self.y += 12
        self.line([(24, self.y), (456, self.y)], '#888888')
        for index, label in enumerate(['Diário', 'Registrar', 'Resumo', 'Perfil']):
            xx = 28 + index * 106
            if label == active:
                self.rect(xx + 5, self.y + 8, 94, 59, '#E5E5E5', '#E5E5E5', 12)
            self.rect(xx + 43, self.y + 18, 18, 17, 'white', '#666666', 3)
            self.label(label, xx, self.y + 42, 12, label == active, width=104, center=True)
        self.y += 82

    def finish(self):
        height = max(720, math.ceil(self.y + 40))
        background = ('rect', 24, 118, 432, height - 150, self.background, INK, 0, 1.3)
        commands = [background] + self.commands
        image = Image.new('RGB', (960, height * 2), 'white')
        draw = ImageDraw.Draw(image)
        svg = [f'<svg xmlns="http://www.w3.org/2000/svg" width="480" height="{height}" viewBox="0 0 480 {height}">',
               f'<title>{escape(self.title)}</title><desc>{escape(self.note)}</desc>',
               '<rect width="100%" height="100%" fill="white"/>']
        title_lines = [(self.title, 24, 28, 23, True, INK), (self.note, 24, 70, 12, False, MUTED)]
        commands = [('text', *entry) for entry in title_lines] + commands
        for command in commands:
            kind, *values = command
            if kind == 'rect':
                x, y, w, h, fill, stroke, radius, width = values
                svg.append(f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{radius}" fill="{fill}" stroke="{stroke}" stroke-width="{width}"/>')
                draw.rounded_rectangle((x*2,y*2,(x+w)*2,(y+h)*2), radius*2, fill=fill, outline=stroke, width=max(1,round(width*2)))
            elif kind == 'text':
                text, x, y, size, bold, color = values
                svg.append(f'<text x="{x}" y="{y}" font-family="Arial, sans-serif" font-size="{size}" font-weight="{700 if bold else 400}" fill="{color}" dominant-baseline="text-before-edge">{escape(text)}</text>')
                draw.text((x*2,y*2), text, font=font(size,bold,2), fill=color, anchor='lt')
            elif kind == 'line':
                points, color, width = values
                svg.append(f'<polyline points="{" ".join(f"{x},{y}" for x,y in points)}" fill="none" stroke="{color}" stroke-width="{width}" stroke-linecap="round" stroke-linejoin="round"/>')
                draw.line([(x*2,y*2) for x,y in points], fill=color, width=max(1,round(width*2)), joint='curve')
            else:
                x, y, w, h, fill, stroke, width = values
                svg.append(f'<ellipse cx="{x+w/2}" cy="{y+h/2}" rx="{w/2}" ry="{h/2}" fill="{fill}" stroke="{stroke}" stroke-width="{width}"/>')
                draw.ellipse((x*2,y*2,(x+w)*2,(y+h)*2), fill=fill, outline=stroke, width=max(1,round(width*2)))
        for x1,y1,x2,y2,text in self.text_bounds:
            assert 24 <= x1 < x2 <= 457 and 118 <= y1 < y2 <= height-32, f'Out of frame: {text}'
        for index, a in enumerate(self.text_bounds):
            for b in self.text_bounds[index+1:]:
                assert not (min(a[2],b[2])-max(a[0],b[0]) > 2 and min(a[3],b[3])-max(a[1],b[1]) > 2), f'Text overlap: {a[4]} / {b[4]}'
        svg.append('</svg>')
        (ROOT / 'svg').mkdir(exist_ok=True)
        (ROOT / 'svg' / f'{self.stem}.svg').write_text('\n'.join(svg), encoding='utf-8')
        image.save(ROOT / f'{self.stem}.png')
        return {'arquivo':self.stem,'titulo':self.title,'nota':self.note,'largura_png':960,'altura_png':height*2}


def auth(register=False):
    c = Wireframe('02-cadastro' if register else '01-login', '02 · Criar conta' if register else '01 · Login')
    c.text(s('app_name'), 17, True, 20)
    with c.card():
        c.text(s('auth_eyebrow'), 12, True)
        c.text(s('auth_title_create' if register else 'auth_title_sign_in'), 24, True)
        c.text(s('auth_subtitle_create' if register else 'auth_subtitle_sign_in'), 14, gap=4)
    with c.card():
        for index, label in enumerate(['Entrar','Criar conta']):
            ww = c.w/2
            xx = c.x+index*ww
            c.rect(xx,c.y,ww,48,'#E5E5E5' if (index==1)==register else 'white')
            c.label(label,xx,c.y+14,14,True,width=ww,center=True)
        c.y += 62
        if register:
            c.input(s('full_name'), height=64)
        c.input(s('email_address'), height=64)
        c.input(s('password'), height=64)
        if register:
            c.input(s('confirm_password'), height=64)
        c.button(s('create_account' if register else 'sign_in'), strong=True)
        c.text(s('have_account' if register else 'need_account'), 14, center=True, gap=4)
    return c


def diary():
    c = Wireframe('03-diario', '03 · Diário')
    with c.card():
        c.text(s('dashboard_badge'), 12, True)
        c.text('Olá, Ana', 25, True)
        c.text(s('dashboard_support_copy'), 14)
        c.button(s('new_entry_cta'), strong=True)
    with c.card():
        c.text(s('motivation_card_title'), 13)
        c.text(s('motivation_card_message'), 17, True)
        xx, yy = c.x+c.w-24, c.y
        c.line([(xx+10,yy),(xx+13,yy+7),(xx+20,yy+10),(xx+13,yy+13),
                (xx+10,yy+20),(xx+7,yy+13),(xx,yy+10),(xx+7,yy+7),(xx+10,yy)])
        c.y += 32
    for index, (label, value) in enumerate([(s('stat_total_entries'),'21'), (s('stat_latest_entry'),'08/10/2026')]):
        xx, w = c.x + index * (c.w/2 + 6), c.w/2 - 6
        c.rect(xx, c.y, w, 98)
        c.label(label, xx+12, c.y+14, 12, width=w-24)
        c.label(value, xx+12, c.y+56, 18, True, width=w-24)
    c.y += 114
    with c.card():
        c.input(s('search_hint'), height=72)
        c.button('Todas as emoções  v')
    c.text('5 de 21 registros exibidos', 13, gap=12, color=MUTED)
    situations = ['Apresentação na faculdade.', 'Uma tarefa nova no trabalho.', 'Uma conversa com um amigo.', 'Organização da agenda.', 'Uma mensagem sem resposta.']
    for index, emotion in enumerate(['Ansiedade','Medo','Alegria','Desânimo','Tristeza']):
        with c.card():
            c.text(f'{8-index:02d}/10/2026, 09:30                       …', 12, gap=16, color=MUTED)
            top = c.y
            c.face(emotion, c.x+12, top+25, 72)
            c.label(emotion, c.x, top+106, 12, width=100, center=True)
            old_x, old_w = c.x, c.w
            c.x += 112
            c.w -= 112
            c.text(s('situation'), 13, True, 5)
            c.text(situations[index], 14, gap=12)
            c.text(s('automatic_thinking'), 13, True, 5)
            c.text('Vou esquecer o que preparei.' if index == 0 else 'Talvez eu não consiga lidar com isso.', 13, gap=10, color=MUTED)
            c.text(f'Intensidade: {8-index}/10', 12, gap=4, color=MUTED)
            c.y = max(c.y, top+143)
            c.x, c.w = old_x, old_w
    c.text('16 registros restantes', 13, gap=10, color=MUTED, center=True)
    c.button(s('show_more_entries'))
    c.nav('Diário')
    return c


def editor(edit=False):
    c = Wireframe('05-editar-registro' if edit else '04-novo-registro',
                  '05 · Editar registro' if edit else '04 · Novo registro')
    c.text('‹  '+s('edit_entry_title' if edit else 'new_entry_title'), 24, True)
    c.text(s('edit_entry_body' if edit else 'new_entry_body'), 14)
    with c.card():
        c.text(s('date_and_time'), 13, True)
        for index, value in enumerate(['08/10/2026','09:30']):
            ww = (c.w-12)/2
            xx = c.x+index*(ww+12)
            c.rect(xx,c.y,ww,48)
            c.label(value,xx,c.y+14,14,True,width=ww,center=True)
        c.y += 62
        c.heading(s('situation'))
        c.text(s('situation_events_question'), 15)
        c.input(s('situation_events_hint'), 'Apresentação na faculdade.' if edit else '', 95)
        c.text(s('situation_sensation_question'), 15)
        c.input(s('situation_sensation_hint'), 'Aperto no peito.' if edit else '', 95)
        c.heading(s('automatic_thinking'))
        c.text(s('automatic_thinking_question'), 15)
        c.input(s('automatic_thinking'), 'Vou esquecer o que preparei.' if edit else '', 106)
        c.scale(s('thought_belief_question'), s('thought_belief_hint'), 7 if edit else None)
        c.emotions('Ansiedade' if edit else None)
        c.scale(s('emotion_intensity_question'), s('emotion_intensity_hint'), 8 if edit else None)
        c.button(s('save_entry'), strong=True)
        if edit:
            c.button(s('delete_entry'))
    return c


def summary():
    c = Wireframe('07-resumo', '07 · Resumo')
    c.text(s('nav_summary'), 26, True)
    c.text(s('summary_subtitle'), 14)
    with c.card():
        c.heading(s('summary_period'))
        for value in ['De: 09/09/2026','Até: 08/10/2026',s('summary_last_30_days')]:
            c.button(value)
    c.button(s('pdf_generate'), red=True, height=56)
    c.text(s('pdf_export_hint'), 13, color=MUTED)
    with c.card():
        c.text(s('summary_total'), 15, color=MUTED)
        c.text('21', 30, True)
        c.text('09/09/2026 a 08/10/2026', 12, color=MUTED)
        c.text(s('summary_frequent'), 16, True)
        c.text('Ansiedade', 23, True)
        c.text('6 registros por emoção', 13, color=MUTED)
    with c.card():
        c.heading(s('summary_weekly'))
        c.text(s('summary_week_hint'), 12, color=MUTED)
        for period, count in [('05/10 a 08/10',4),('28/09 a 04/10',6),('21/09 a 27/09',5),('14/09 a 20/09',4),('09/09 a 13/09',2)]:
            c.text(f'{period}                    {count} registros', 14, gap=16)
    c.nav('Resumo')
    return c


def profile():
    c = Wireframe('08-perfil', '08 · Perfil')
    c.text(s('profile_title'), 26, True)
    c.text(s('profile_subtitle'), 14)
    with c.card():
        c.heading(s('account_details'))
        for label, value in [(s('name_label'),'Ana Oliveira'),(s('email_label'),'ana@example.com'),(s('member_since_label'),'01/09/2026')]:
            c.text(label, 12, color=MUTED, gap=5)
            c.text(value, 17, True, 16)
    with c.card():
        c.heading(s('quick_actions'))
        c.button(s('open_journal'))
        c.button(s('open_capture'), strong=True)
        c.button(s('notification_settings'))
        c.text(s('log_out'), 14, center=True, gap=10)
    c.nav('Perfil')
    return c


def dialog(kind):
    stem, title = {'details':('06-detalhes','06 · Detalhes do registro'),
                   'delete':('09-exclusao','09 · Confirmar exclusão'),
                   'pdf':('10-pdf-pronto','10 · PDF pronto')}[kind]
    c = Wireframe(stem, title, 'Diálogo do aplicativo · tela de origem ao fundo', modal=True)
    c.text('Resumo' if kind == 'pdf' else 'Diário', 24, True, 40, MUTED)
    with c.card(modal=True):
        if kind == 'details':
            c.heading(s('record_detail_title'))
            for label, value in [('Data e hora','08/10/2026, 09:30'), ('Situação - eventos ou recordações','Apresentação na faculdade.'),
                                 ('Sensação aflitiva','Aperto no peito.'), ('Pensamento automático','Vou esquecer o que preparei.'),
                                 ('Quanto acreditou no pensamento','7/10'), ('Emoção','Ansiedade'),('Intensidade','8/10')]:
                c.text(label, 13, True, 4)
                c.text(value, 14, gap=16)
            c.button(s('edit'), strong=True)
            c.button(s('delete'))
            c.button(s('close'))
        elif kind == 'delete':
            c.heading(s('delete_entry_title'))
            c.text(s('delete_entry_message'), 15, gap=26)
            c.button(s('delete'), strong=True)
            c.button(s('cancel'))
        else:
            c.heading(s('pdf_ready'))
            c.text(s('pdf_ready_message'), 15, gap=26)
            c.button(s('pdf_share'), strong=True)
            c.button(s('close'))
            c.button(s('pdf_save'))
    c.y += 70
    c.nav('Resumo' if kind == 'pdf' else 'Diário')
    return c


def system_share():
    c = Wireframe('11-compartilhar-pdf','11 · Compartilhar PDF', 'Tela do Android · aplicativos e disposição ilustrativos')
    c.text(s('pdf_share'), 24, True)
    with c.card():
        c.text('PDF', 20, True)
        c.text('mind-check-registros-2026-10-08…pdf', 13)
        c.text('Arquivo gerado com os registros da conta.', 13, color=MUTED)
    c.text('Escolha um aplicativo', 16, True)
    for label in ['WhatsApp','Gmail','Drive','Outros aplicativos']:
        c.button(label)
    c.text('A lista depende dos aplicativos instalados.', 12, color=MUTED)
    return c


def system_save():
    c = Wireframe('12-salvar-pdf','12 · Salvar PDF', 'Seletor de arquivos do Android · aparência ilustrativa')
    c.text('‹  Salvar em', 24, True)
    c.button('Downloads  v')
    c.text('Arquivos desta pasta', 14, True, gap=18)
    for label in ['Pasta de documentos','Arquivo anterior.pdf']:
        c.button(label)
    c.y += 70
    c.input('Nome do arquivo', 'mind-check-registros-2026-10-08…pdf', 86)
    c.button('Salvar', strong=True)
    return c


def notifications():
    c = Wireframe('13-notificacoes','13 · Notificações', 'Área de notificações do Android · exemplos fictícios')
    c.text('Notificações', 24, True)
    with c.card():
        c.text('Mind Check · 09:00', 12, True, color=MUTED)
        c.text('Um momento para você, Ana', 17, True)
        c.text('Cada pequeno passo de cuidado com você tem valor. Respeite o seu ritmo hoje.', 14)
        c.face('Alegria', c.x+c.w-32, c.y, 28)
        c.y += 40
    with c.card():
        c.text('Mind Check · Agora', 12, True, color=MUTED)
        c.text('Parabéns pelo seu passo, Ana!', 17, True)
        c.text('Você reservou um momento para se ouvir. Esse cuidado com você merece ser reconhecido.', 14)
        c.face('Alegria', c.x+c.w-32, c.y, 28)
        c.y += 40
    return c


def generate():
    screens = [auth(),auth(True),diary(),editor(),editor(True),dialog('details'),summary(),profile(),
               dialog('delete'),dialog('pdf'),system_share(),system_save(),notifications()]
    manifest = {'atualizado_em': DATE, 'dados':'Fictícios', 'telas':[screen.finish() for screen in screens]}
    (ROOT/'manifesto.json').write_text(json.dumps(manifest,ensure_ascii=False,indent=2),encoding='utf-8')
    thumbs = []
    for entry in manifest['telas']:
        image = Image.open(ROOT/f"{entry['arquivo']}.png")
        thumb = Image.new('RGB',(320,550),'#F3F3F3')
        image.thumbnail((308,520))
        thumb.paste(image,((320-image.width)//2,10))
        thumbs.append(thumb)
    overview = Image.new('RGB',(320*4,550*4),'#F3F3F3')
    for index, thumb in enumerate(thumbs):
        overview.paste(thumb,((index%4)*320,(index//4)*550))
    overview.save(ROOT/'visao-geral.png')
    with ZipFile(PROJECT/'docs/wireframes-mind-check.zip','w',ZIP_DEFLATED) as archive:
        for entry in manifest['telas']:
            stem = entry['arquivo']
            archive.write(ROOT/f'{stem}.png',f'wireframes/{stem}.png')
            archive.write(ROOT/'svg'/f'{stem}.svg',f'wireframes/svg/{stem}.svg')
        # The extracted gallery must not link to its containing ZIP.
        gallery = (ROOT/'index.html').read_text(encoding='utf-8')
        gallery = gallery.replace('<a href="../wireframes-mind-check.zip" download>Baixar todos em ZIP</a>', '')
        archive.writestr('wireframes/index.html', gallery)
        for filename in ['prompts.md','correcoes.md','gerar_wireframes.py','manifesto.json','visao-geral.png']:
            archive.write(ROOT/filename,f'wireframes/{filename}')
        previous = ROOT/'arquivo/versao-anterior-2026-10-08.zip'
        if previous.exists():
            archive.write(previous, f'wireframes/arquivo/{previous.name}')
    print(f"Gerados {len(screens)} wireframes PNG/SVG; texto validado sem cortes ou sobreposições.")


if __name__ == '__main__':
    generate()
