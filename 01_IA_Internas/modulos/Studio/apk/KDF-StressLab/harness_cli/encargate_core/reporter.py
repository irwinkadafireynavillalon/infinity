import os
import json
import time
import shutil
import subprocess
from datetime import datetime
from typing import Dict, Any

from rich.console import Console
from rich.table import Table
from rich.panel import Panel
from rich.text import Text

class ReportGenerator:
    """
    Generador de reportes visuales con Rich y exportador a JSON y Markdown.
    """

    PRIMARY_REPORT_DIR = "/data/data/com.termux/files/home/Enpresa-O/05_Boveda_y_Documentacion/KDF-Reports"
    LOCAL_FALLBACK_DIR = "/data/data/com.termux/files/home/KDF-StressLab/reports"

    def __init__(self, console: Console = None):
        self.console = console or Console()

    def calculate_score(self, summary: Dict[str, Any]) -> Dict[str, Any]:
        score = 100.0
        syntax_ok = summary.get("syntax", {}).get("valid", True)
        if not syntax_ok:
            score -= 30.0

        crashes_count = summary.get("telemetry", {}).get("total_crashes", 0)
        ignored_count = summary.get("telemetry", {}).get("ignored_warnings_count", 0)
        failed_activities = len(summary.get("fuzzing", {}).get("failed_activities", []))

        score -= (crashes_count * 25.0)
        score -= (failed_activities * 15.0)
        score -= min(15.0, (ignored_count * 1.5))

        final_score = max(0.0, round(score, 1))

        if final_score >= 85:
            verdict = "🟢 APROBADA (Alta Resiliencia y Estabilidad)"
            badge_color = "green"
        elif final_score >= 60:
            verdict = "🟡 ADVERTENCIA (Requiere Optimización de Fluidez)"
            badge_color = "yellow"
        else:
            verdict = "🔴 RECHAZADA (Inestable bajo Estrés o Errores de Sintaxis)"
            badge_color = "red"

        return {
            "score": final_score,
            "verdict": verdict,
            "badge_color": badge_color
        }

    def print_terminal_report(self, summary: Dict[str, Any]):
        calc = self.calculate_score(summary)
        pkg = summary.get("manifest", {}).get("package_name", "Desconocido")
        ver = summary.get("manifest", {}).get("version_name", "1.0")
        target_sdk = summary.get("manifest", {}).get("target_sdk", "N/A")

        # 1. Cabecera
        header_text = Text()
        header_text.append("⚡ KDF ENCARGATE · REPORTE DE EMULACIÓN Y PRUEBAS ⚡\n", style="bold magenta")
        header_text.append(f"Paquete Objetivo : {pkg} (v{ver})\n", style="cyan")
        header_text.append(f"Target SDK       : Android {target_sdk}\n", style="cyan")
        header_text.append(f"Puntuación       : {calc['score']} / 100\n", style=f"bold {calc['badge_color']}")
        header_text.append(f"Veredicto        : {calc['verdict']}", style=f"bold {calc['badge_color']}")
        self.console.print(Panel(header_text, border_style="magenta"))

        # 2. Tabla de Resultados por Categoría
        table = Table(title="📊 Desglose de Pruebas", border_style="blue")
        table.add_column("Fase / Categoría", style="bold cyan")
        table.add_column("Estado", justify="center")
        table.add_column("Detalle Clave", style="dim")

        # Sintaxis
        syntax_res = summary.get("syntax", {})
        syn_ok = syntax_res.get("valid", True)
        table.add_row(
            "1. Sintaxis & Bytecode",
            "[green]PASÓ[/green]" if syn_ok else "[red]FALLÓ[/red]",
            f"{len(syntax_res.get('errors', []))} errores, {len(syntax_res.get('warnings', []))} advertencias"
        )

        # Superficie & Fuzzing
        fuzz_res = summary.get("fuzzing", {})
        failed_act = len(fuzz_res.get("failed_activities", []))
        table.add_row(
            "2. Funciones & Componentes",
            "[green]PASÓ[/green]" if failed_act == 0 else "[yellow]ALERTA[/yellow]",
            f"{fuzz_res.get('tested_activities', 0)} actividades probadas, {failed_act} excepciones"
        )

        # Estrés y Caos
        chaos_res = summary.get("chaos", {})
        table.add_row(
            "3. Caos & Fatiga Extrema",
            "[green]RESISTIÓ[/green]",
            f"{chaos_res.get('events_completed', 0)} eventos Monkey, {chaos_res.get('lmk_injections', 0)} inyecciones LMK"
        )

        # Telemetría y Errores Ignorados
        tele_res = summary.get("telemetry", {})
        crash_c = tele_res.get("total_crashes", 0)
        ign_c = tele_res.get("ignored_warnings_count", 0)
        table.add_row(
            "4. Errores Fatales & ANR",
            "[green]0 Crashes[/green]" if crash_c == 0 else f"[red]{crash_c} CRASHES[/red]",
            f"{crash_c} fallos fatales registrados"
        )
        table.add_row(
            "5. Excepciones Ignoradas",
            "[green]0 Ignoradas[/green]" if ign_c == 0 else f"[yellow]{ign_c} Alertas[/yellow]",
            f"{ign_c} trazas silenciadas cazadas en logcat"
        )

        self.console.print(table)

        # 3. Mostrar Crashes o Advertencias si existen
        if crash_c > 0:
            crash_text = "\n".join([f"• [{c.get('timestamp')}] {c.get('raw')}" for c in tele_res.get("crashes", [])[:5]])
            self.console.print(Panel(crash_text, title="💥 Crashes Capturados", border_style="red"))

        if ign_c > 0:
            ign_text = "\n".join([f"• {w[:120]}" for w in tele_res.get("ignored_warnings", [])[:4]])
            self.console.print(Panel(ign_text, title="⚠️ Excepciones Silenciadas / Ignoradas Cazadas", border_style="yellow"))

    def export_reports(self, summary: Dict[str, Any]) -> str:
        calc = self.calculate_score(summary)
        summary["calculated_verdict"] = calc

        target_dir = self.PRIMARY_REPORT_DIR
        try:
            os.makedirs(target_dir, exist_ok=True)
        except Exception:
            target_dir = self.LOCAL_FALLBACK_DIR
            os.makedirs(target_dir, exist_ok=True)

        pkg = summary.get("manifest", {}).get("package_name", "app")
        ts = int(time.time())
        date_str = datetime.now().strftime("%Y-%m-%d %H:%M:%S")

        json_file = os.path.join(target_dir, f"reporte_encargate_{pkg}_{ts}.json")
        md_file = os.path.join(target_dir, f"reporte_encargate_{pkg}_{ts}.md")

        # Guardar JSON
        with open(json_file, "w", encoding="utf-8") as f:
            json.dump(summary, f, indent=4, ensure_ascii=False)

        # Guardar Markdown
        with open(md_file, "w", encoding="utf-8") as f:
            f.write(f"# Reporte de Emulación y Estrés: {pkg}\n\n")
            f.write(f"- **Fecha:** {date_str}\n")
            f.write(f"- **Puntuación de Resiliencia:** {calc['score']} / 100\n")
            f.write(f"- **Veredicto:** {calc['verdict']}\n")
            f.write(f"- **Versión:** {summary.get('manifest', {}).get('version_name')}\n")
            f.write(f"- **Target SDK:** {summary.get('manifest', {}).get('target_sdk')}\n\n")
            f.write("## Resumen de Ejecución\n\n")
            f.write(f"- **Eventos Monkey Inyectados:** {summary.get('chaos', {}).get('events_completed', 0)}\n")
            f.write(f"- **Inyecciones de Memoria Crítica (LMK):** {summary.get('chaos', {}).get('lmk_injections', 0)}\n")
            f.write(f"- **Crashes Fatales:** {summary.get('telemetry', {}).get('total_crashes', 0)}\n")
            f.write(f"- **Excepciones Silenciadas/Ignoradas:** {summary.get('telemetry', {}).get('ignored_warnings_count', 0)}\n\n")

            crashes = summary.get("telemetry", {}).get("crashes", [])
            if crashes:
                f.write("### Detalle de Crashes\n```\n")
                for c in crashes:
                    f.write(f"{c.get('raw')}\n")
                f.write("```\n\n")

            ignored = summary.get("telemetry", {}).get("ignored_warnings", [])
            if ignored:
                f.write("### Excepciones Ignoradas Detectadas\n```\n")
                for ign in ignored:
                    f.write(f"{ign}\n")
                f.write("```\n")

        # Disparar notificación nativa en Android mediante Termux:API
        self.send_native_notification(
            title=f"⚡ ENCARGATE: {pkg}",
            content=f"Veredicto: {calc['verdict'].split(' ')[0]} | Puntuación: {calc['score']}/100",
            score=calc['score'],
            verdict=calc['verdict']
        )

        return md_file

    def send_native_notification(self, title: str, content: str, score: float = None, verdict: str = None):
        """Envía una notificación nativa a la barra de estado de Android mediante termux-notification."""
        termux_notif = shutil.which("termux-notification")
        if not termux_notif:
            return

        cmd = [
            termux_notif,
            "--title", title,
            "--content", content,
            "--priority", "high",
            "--vibrate", "150,100,150"
        ]
        try:
            subprocess.run(cmd, capture_output=True, timeout=5)
        except Exception:
            pass
