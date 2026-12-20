package me.ibrahimyilmaz.kiel.core

import androidx.collection.SimpleArrayMap
import com.google.common.truth.Truth.assertThat
import com.nhaarman.mockitokotlin2.mock
import com.nhaarman.mockitokotlin2.never
import com.nhaarman.mockitokotlin2.verify
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test

class RecyclerViewHolderRendererTest {

    private lateinit var itemTypes: SimpleArrayMap<Class<*>, Int>

    private lateinit var bindViewHolderListeners:
        SimpleArrayMap<Class<*>, OnBindViewHolder<Any, RecyclerViewHolder<Any>>>

    private lateinit var bindViewHolderWithPayloadListeners:
        SimpleArrayMap<Class<*>, OnBindViewHolderWithPayload<Any, RecyclerViewHolder<Any>>>

    private lateinit var viewTypeConditions:
        SimpleArrayMap<Class<*>, MutableList<Pair<Int, ViewTypeCondition<Any>?>>>

    private lateinit var bindViewHolderListenersByViewType:
        SimpleArrayMap<Int, OnBindViewHolder<Any, RecyclerViewHolder<Any>>>

    private lateinit var bindViewHolderWithPayloadListenersByViewType:
        SimpleArrayMap<Int, OnBindViewHolderWithPayload<Any, RecyclerViewHolder<Any>>>

    private lateinit var renderer: RecyclerViewHolderRenderer<Any, RecyclerViewHolder<Any>>

    @Before
    fun setUp() {
        itemTypes = SimpleArrayMap()
        bindViewHolderListeners = SimpleArrayMap()
        bindViewHolderWithPayloadListeners = SimpleArrayMap()
        viewTypeConditions = SimpleArrayMap()
        bindViewHolderListenersByViewType = SimpleArrayMap()
        bindViewHolderWithPayloadListenersByViewType = SimpleArrayMap()
    }

    @Test
    fun `Should return item view type for the given item`() {
        // GIVEN
        val expectedItemViewType = 1
        setUpItemTypes(Any(), expectedItemViewType)

        renderer =
            RecyclerViewHolderRenderer(
                itemTypes,
                bindViewHolderListeners,
                bindViewHolderWithPayloadListeners
            )
        // WHEN
        val actualItemViewType = renderer.getItemViewType(Any())

        // THEN
        assertThat(actualItemViewType).isEqualTo(expectedItemViewType)
    }

    @Test
    fun `Should render viewHolder with the given viewHolder and item`() {
        // GIVEN
        renderer =
            RecyclerViewHolderRenderer(
                itemTypes,
                bindViewHolderListeners,
                bindViewHolderWithPayloadListeners
            )
        val viewHolder = mock<RecyclerViewHolder<Any>>()
        val position = 1
        val item = Any()

        // WHEN
        renderer.renderViewHolder(viewHolder, position, item)

        // THEN
        verify(viewHolder).bind(position, item)
    }

    @Test
    fun `Should notify the ViewHolderBound listener`() {
        // GIVEN
        val onBoundListener = mock<OnBindViewHolder<Any, RecyclerViewHolder<Any>>>()
        setUpViewHolderBoundListeners(Any(), onBoundListener)
        renderer =
            RecyclerViewHolderRenderer(
                itemTypes,
                bindViewHolderListeners,
                bindViewHolderWithPayloadListeners
            )
        val viewHolder = mock<RecyclerViewHolder<Any>>()
        val position = 1
        val item = Any()

        // WHEN
        renderer.renderViewHolder(viewHolder, position, item)

        // THEN
        verify(onBoundListener).invoke(viewHolder, position, item)
    }

    @Test
    fun `Should render viewHolder with the given viewHolder, item and payload`() {
        // GIVEN
        renderer =
            RecyclerViewHolderRenderer(
                itemTypes,
                bindViewHolderListeners,
                bindViewHolderWithPayloadListeners
            )
        val viewHolder = mock<RecyclerViewHolder<Any>>()
        val position = 1
        val item = Any()
        val payloads = mock<List<Any>>()

        // WHEN
        renderer.renderViewHolder(viewHolder, position, item, payloads)

        // THEN
        verify(viewHolder).bind(position, item, payloads)
    }

    @Test
    fun `Should notify onBindViewHolderWithPayload listener`() {
        // GIVEN
        val onBoundListener = mock<OnBindViewHolderWithPayload<Any, RecyclerViewHolder<Any>>>()
        setUpViewHolderBoundWithPayloadListeners(Any(), onBoundListener)
        renderer =
            RecyclerViewHolderRenderer(
                itemTypes,
                bindViewHolderListeners,
                bindViewHolderWithPayloadListeners
            )
        val viewHolder = mock<RecyclerViewHolder<Any>>()
        val position = 1
        val item = Any()
        val payloads = mock<List<Any>>()

        // WHEN
        renderer.renderViewHolder(viewHolder, position, item, payloads)

        // THEN
        verify(onBoundListener).invoke(viewHolder, position, item, payloads)
    }

    @Test
    fun `Should return view type based on position condition`() {
        // GIVEN
        val headViewType = 1
        val subViewType = 2
        setUpViewTypeConditions(
            Any(),
            listOf(
                headViewType to { position, _ -> position % 2 == 1 },
                subViewType to { position, _ -> position % 2 == 0 }
            )
        )
        renderer = rendererWithConditions()

        // WHEN & THEN
        // Head on odd positions, Sub on even positions, for the same item type.
        assertThat(renderer.getItemViewType(1, Any())).isEqualTo(headViewType)
        assertThat(renderer.getItemViewType(3, Any())).isEqualTo(headViewType)
        assertThat(renderer.getItemViewType(0, Any())).isEqualTo(subViewType)
        assertThat(renderer.getItemViewType(2, Any())).isEqualTo(subViewType)
    }

    @Test
    fun `Should return view type based on item condition`() {
        // GIVEN
        val headViewType = 1
        val subViewType = 2
        setUpViewTypeConditions(
            ConditionalItem(isHead = true),
            listOf(
                headViewType to { _, item -> (item as ConditionalItem).isHead },
                subViewType to null
            )
        )
        renderer = rendererWithConditions()

        // WHEN & THEN
        assertThat(renderer.getItemViewType(0, ConditionalItem(isHead = true)))
            .isEqualTo(headViewType)
        assertThat(renderer.getItemViewType(0, ConditionalItem(isHead = false)))
            .isEqualTo(subViewType)
    }

    @Test
    fun `Should use unconditional registration as fallback`() {
        // GIVEN
        setUpViewTypeConditions(
            Any(),
            listOf(
                1 to { position, _ -> position == 0 },
                2 to null
            )
        )
        renderer = rendererWithConditions()

        // WHEN & THEN
        assertThat(renderer.getItemViewType(0, Any())).isEqualTo(1)
        assertThat(renderer.getItemViewType(5, Any())).isEqualTo(2)
        assertThat(renderer.getItemViewType(Any())).isEqualTo(2)
    }

    @Test
    fun `Should throw when no condition matches`() {
        // GIVEN
        setUpViewTypeConditions(
            Any(),
            listOf(1 to { position, _ -> position % 2 == 1 })
        )
        renderer = rendererWithConditions()

        // WHEN & THEN
        val exception = assertThrows(IllegalStateException::class.java) {
            renderer.getItemViewType(2, Any())
        }
        assertThat(exception.message).contains("position 2")
    }

    @Test
    fun `Should notify bind listener of matched view type`() {
        // GIVEN
        val headListener = mock<OnBindViewHolder<Any, RecyclerViewHolder<Any>>>()
        val subListener = mock<OnBindViewHolder<Any, RecyclerViewHolder<Any>>>()
        bindViewHolderListenersByViewType.put(1, headListener)
        bindViewHolderListenersByViewType.put(2, subListener)
        setUpViewTypeConditions(
            Any(),
            listOf(
                1 to { position, _ -> position % 2 == 1 },
                2 to { position, _ -> position % 2 == 0 }
            )
        )
        renderer = rendererWithConditions()
        val viewHolder = mock<RecyclerViewHolder<Any>>()
        val item = Any()

        // WHEN
        renderer.renderViewHolder(viewHolder, 1, item)

        // THEN
        verify(viewHolder).bind(1, item)
        verify(headListener).invoke(viewHolder, 1, item)
        verify(subListener, never()).invoke(viewHolder, 1, item)
    }

    @Test
    fun `Should notify bind listener with payload of matched view type`() {
        // GIVEN
        val headListener =
            mock<OnBindViewHolderWithPayload<Any, RecyclerViewHolder<Any>>>()
        val subListener =
            mock<OnBindViewHolderWithPayload<Any, RecyclerViewHolder<Any>>>()
        bindViewHolderWithPayloadListenersByViewType.put(1, headListener)
        bindViewHolderWithPayloadListenersByViewType.put(2, subListener)
        setUpViewTypeConditions(
            Any(),
            listOf(
                1 to { position, _ -> position % 2 == 1 },
                2 to { position, _ -> position % 2 == 0 }
            )
        )
        renderer = rendererWithConditions()
        val viewHolder = mock<RecyclerViewHolder<Any>>()
        val item = Any()
        val payloads = listOf<Any>("payload")

        // WHEN
        renderer.renderViewHolder(viewHolder, 2, item, payloads)

        // THEN
        verify(viewHolder).bind(2, item, payloads)
        verify(subListener).invoke(viewHolder, 2, item, payloads)
        verify(headListener, never()).invoke(viewHolder, 2, item, payloads)
    }

    private fun rendererWithConditions() =
        RecyclerViewHolderRenderer(
            itemTypes,
            bindViewHolderListeners,
            bindViewHolderWithPayloadListeners,
            viewTypeConditions,
            bindViewHolderListenersByViewType,
            bindViewHolderWithPayloadListenersByViewType
        )

    private fun setUpViewTypeConditions(
        item: Any,
        conditions: List<Pair<Int, ViewTypeCondition<Any>?>>
    ) {
        viewTypeConditions.put(item.javaClass, conditions.toMutableList())
    }

    private fun setUpViewHolderBoundListeners(
        item: Any,
        listener: OnBindViewHolder<Any, RecyclerViewHolder<Any>>
    ) {
        bindViewHolderListeners.put(item.javaClass, listener)
    }

    private fun setUpViewHolderBoundWithPayloadListeners(
        item: Any,
        listener: OnBindViewHolderWithPayload<Any, RecyclerViewHolder<Any>>
    ) {
        bindViewHolderWithPayloadListeners.put(item.javaClass, listener)
    }

    private fun setUpItemTypes(item: Any, itemViewType: Int) {
        itemTypes.put(item.javaClass, itemViewType)
    }
}

private data class ConditionalItem(val isHead: Boolean)