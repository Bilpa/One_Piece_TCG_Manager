package com.billp.onepiecetcgmanager.data.images

import coil3.map.Mapper
import coil3.request.Options
import com.billp.onepiecetcgmanager.domain.model.Card

/** Lets a [Card] be loaded directly: from its saved image if there is one, otherwise from its URL. */
class CardImageMapper(private val imageStore: CardImageStore) : Mapper<Card, Any> {

    override fun map(data: Card, options: Options): Any? = imageStore.imageModel(data)
}
