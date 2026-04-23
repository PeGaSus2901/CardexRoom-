package com.example.ej26cardexroom

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ej26cardexroom.data.local.CardexRepository
import com.example.ej26cardexroom.data.local.AppDatabase
import com.example.ej26cardexroom.data.local.CardexDetalle
import com.example.ej26cardexroom.data.local.MateriaEntity
import com.example.ej26cardexroom.viewmodel.CardexViewModel
import com.example.ej26cardexroom.viewmodel.ModoFiltro
import kotlinx.coroutines.launch
import androidx.compose.ui.platform.LocalContext

class MainActivity : ComponentActivity() {

    private val viewModel: CardexViewModel by viewModels {
        val db = AppDatabase.getDatabase(this)
        val repository = CardexRepository(
            materiaDao = db.materiaDao(),
            cardexDao = db.cardexDao()
        )
        CardexViewModel.Factory(repository)
    }

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    CardexScreen(viewModel = viewModel)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CardexScreen(
    viewModel: CardexViewModel = viewModel()
) {
    val materias by viewModel.materias.collectAsStateWithLifecycle()
    val registros by viewModel.registros.collectAsStateWithLifecycle()
    val modoFiltro by viewModel.modoFiltro.collectAsStateWithLifecycle()
    val creditosAprobados by viewModel.creditosAprobados.collectAsStateWithLifecycle()
    val creditosVisibles by viewModel.totalCreditosVisibles.collectAsStateWithLifecycle()
    val promedio by viewModel.promedio.collectAsStateWithLifecycle()

    val scope = rememberCoroutineScope()
    var semestreFiltroTexto by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Cárdex Académico") }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(12.dp)
                .verticalScroll(rememberScrollState())
        ) {
            val context = LocalContext.current
            FormularioCardex(
                materias = materias,
                materiaSeleccionada = viewModel.materiaSeleccionada,
                semestreCursado = viewModel.semestreCursado,
                anio = viewModel.anio,
                periodo = viewModel.periodo,
                calificacion = viewModel.calificacion,
                editando = viewModel.editandoId != null,
                onMateriaSeleccionada = { viewModel.seleccionarMateria(it) },
                onSemestreChange = { viewModel.semestreCursado = it },
                onAnioChange = { viewModel.anio = it },
                onPeriodoChange = { viewModel.periodo = it },
                onCalificacionChange = { viewModel.calificacion = it },
                onGuardar = {
                    scope.launch {
                        val mensaje = viewModel.guardar()
                        Toast.makeText(context, mensaje, Toast.LENGTH_SHORT).show()
                    }
                },
                onLimpiar = { viewModel.limpiarFormulario() }
            )

            Spacer(modifier = Modifier.height(12.dp))

            ResumenCard(
                modo = modoFiltro,
                semestre = semestreFiltroTexto,
                creditosAprobados = creditosAprobados,
                creditosFiltrados = creditosVisibles,
                promedio = promedio
            )

            Spacer(modifier = Modifier.height(12.dp))

            FiltrosCard(
                modoFiltro = modoFiltro,
                semestreFiltroTexto = semestreFiltroTexto,
                onModoSeleccionado = { viewModel.setModoFiltro(it) },
                onSemestreFiltroChange = {
                    semestreFiltroTexto = it
                    viewModel.setSemestreFiltro(it)
                }
            )

            Spacer(modifier = Modifier.height(12.dp))

            val titulo = when (modoFiltro) {
                ModoFiltro.TODOS -> "Materias con Calificación"
                ModoFiltro.POR_SEMESTRE -> "Materias del Semestre $semestreFiltroTexto"
                ModoFiltro.FALTANTES -> "Materias Pendientes por Cursar"
            }

            Text(
                text = titulo,
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.height(8.dp))
            
            ListaRegistros(
                registros = registros,
                onEditar = { viewModel.cargarParaEditar(it) },
                onEliminar = { viewModel.eliminar(it) }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormularioCardex(
    materias: List<MateriaEntity>,
    materiaSeleccionada: MateriaEntity?,
    semestreCursado: String,
    anio: String,
    periodo: String,
    calificacion: String,
    editando: Boolean,
    onMateriaSeleccionada: (MateriaEntity) -> Unit,
    onSemestreChange: (String) -> Unit,
    onAnioChange: (String) -> Unit,
    onPeriodoChange: (String) -> Unit,
    onCalificacionChange: (String) -> Unit,
    onGuardar: () -> Unit,
    onLimpiar: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    ElevatedCard(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = if (editando) "Editar Calificación" else "Registrar Calificación",
                style = MaterialTheme.typography.titleMedium
            )

            Spacer(modifier = Modifier.height(8.dp))

            Box(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = materiaSeleccionada?.let { "${it.clave} - ${it.nombre}" } ?: "",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Seleccionar Materia") },
                    modifier = Modifier.fillMaxWidth(),
                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
                    }
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clickable { expanded = true }
                )

                DropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false },
                    modifier = Modifier.fillMaxWidth(0.9f)
                ) {
                    materias.forEach { materia ->
                        DropdownMenuItem(
                            text = { 
                                Column {
                                    Text(materia.nombre, style = MaterialTheme.typography.bodyLarge)
                                    Text("${materia.clave} - Semestre Plan: ${materia.semestrePlan}", 
                                        style = MaterialTheme.typography.bodySmall)
                                }
                            },
                            onClick = {
                                onMateriaSeleccionada(materia)
                                expanded = false
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = semestreCursado,
                    onValueChange = onSemestreChange,
                    label = { Text("Sem. Cursado") },
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = anio,
                    onValueChange = onAnioChange,
                    label = { Text("Año") },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text("Período")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = periodo == "Enero-Junio",
                    onClick = { onPeriodoChange("Enero-Junio") },
                    label = { Text("Enero-Junio") }
                )
                FilterChip(
                    selected = periodo == "Agosto-Diciembre",
                    onClick = { onPeriodoChange("Agosto-Diciembre") },
                    label = { Text("Agosto-Diciembre") }
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = calificacion,
                onValueChange = onCalificacionChange,
                label = { Text("Calificación (0-100)") },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onGuardar) {
                    Text(if (editando) "Actualizar" else "Guardar")
                }
                TextButton(onClick = onLimpiar) {
                    Text("Limpiar")
                }
            }
        }
    }
}

@Composable
fun ResumenCard(
    modo: ModoFiltro,
    semestre: String,
    creditosAprobados: Int,
    creditosFiltrados: Int,
    promedio: Double
) {
    val etiquetaFiltro = when(modo) {
        ModoFiltro.TODOS -> "Total Créditos Aprobados"
        ModoFiltro.POR_SEMESTRE -> "Créditos del Semestre ${if(semestre.isEmpty()) "Seleccionado" else semestre}"
        ModoFiltro.FALTANTES -> "Total Créditos Pendientes"
    }

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text("Resumen Académico", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(4.dp))
            
            if (modo != ModoFiltro.TODOS) {
                Text("Avance Global: $creditosAprobados créditos aprobados")
            }
            
            Text(
                "$etiquetaFiltro: $creditosFiltrados",
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.titleMedium
            )
            
            Text("Promedio General: ${"%.2f".format(promedio)}")
        }
    }
}

@Composable
fun FiltrosCard(
    modoFiltro: ModoFiltro,
    semestreFiltroTexto: String,
    onModoSeleccionado: (ModoFiltro) -> Unit,
    onSemestreFiltroChange: (String) -> Unit
) {
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text("Filtrar por:", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AssistChip(
                    onClick = { onModoSeleccionado(ModoFiltro.TODOS) },
                    label = { Text("Todas") },
                    leadingIcon = { if(modoFiltro == ModoFiltro.TODOS) Text("✓") }
                )
                AssistChip(
                    onClick = { onModoSeleccionado(ModoFiltro.POR_SEMESTRE) },
                    label = { Text("Semestre") },
                    leadingIcon = { if(modoFiltro == ModoFiltro.POR_SEMESTRE) Text("✓") }
                )
                AssistChip(
                    onClick = { onModoSeleccionado(ModoFiltro.FALTANTES) },
                    label = { Text("Pendientes") },
                    leadingIcon = { if(modoFiltro == ModoFiltro.FALTANTES) Text("✓") }
                )
            }

            if (modoFiltro == ModoFiltro.POR_SEMESTRE) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = semestreFiltroTexto,
                    onValueChange = onSemestreFiltroChange,
                    label = { Text("Número de semestre del plan") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun ListaRegistros(
    registros: List<CardexDetalle>,
    onEditar: (CardexDetalle) -> Unit,
    onEliminar: (CardexDetalle) -> Unit
) {
    if (registros.isEmpty()) {
        Text("No se encontraron materias.", modifier = Modifier.padding(16.dp))
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        registros.forEach { item ->
            val esPendiente = item.calificacion == null
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = if (esPendiente) 
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f) 
                    else 
                        MaterialTheme.colorScheme.surface
                )
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            text = "${item.materiaClave} - ${item.nombre}",
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.weight(1f)
                        )
                        if (esPendiente) {
                            Text(
                                "PENDIENTE", 
                                color = Color.Red,
                                style = MaterialTheme.typography.labelLarge
                            )
                        } else {
                            Text(
                                "Nota: ${item.calificacion}",
                                style = MaterialTheme.typography.titleMedium,
                                color = if ((item.calificacion ?: 0) >= 70) Color(0xFF2E7D32) else Color.Red
                            )
                        }
                    }
                    
                    Text("Créditos: ${item.creditos} | Semestre Plan: ${item.semestrePlan}")
                    
                    if (!esPendiente) {
                        Text("Cursada en: Sem ${item.semestreCursado}, ${item.anio} (${item.periodo})")
                        
                        Row(
                            horizontalArrangement = Arrangement.End,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            TextButton(onClick = { onEditar(item) }) {
                                Text("Editar")
                            }
                            TextButton(onClick = { onEliminar(item) }) {
                                Text("Eliminar", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    } else {
                        TextButton(onClick = { onEditar(item) }) {
                            Text("Registrar Calificación")
                        }
                    }
                }
            }
        }
    }
}
