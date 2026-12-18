/*
 * Copyright (c) 2002-2026, City of Paris
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions
 * are met:
 *
 *  1. Redistributions of source code must retain the above copyright notice
 *     and the following disclaimer.
 *
 *  2. Redistributions in binary form must reproduce the above copyright notice
 *     and the following disclaimer in the documentation and/or other materials
 *     provided with the distribution.
 *
 *  3. Neither the name of 'Mairie de Paris' nor 'Lutece' nor the names of its
 *     contributors may be used to endorse or promote products derived from
 *     this software without specific prior written permission.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS"
 * AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
 * IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE
 * ARE DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDERS OR CONTRIBUTORS BE
 * LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR
 * CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF
 * SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS
 * INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN
 * CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE)
 * ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED OF THE
 * POSSIBILITY OF SUCH DAMAGE.
 *
 * License 1.0
 */
package fr.paris.lutece.plugins.profiles.web;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.lang.reflect.Field;
import java.util.Map;

import org.jboss.weld.proxy.WeldClientProxy;
import org.junit.jupiter.api.Test;

import fr.paris.lutece.plugins.profiles.business.ProfileFilter;
import fr.paris.lutece.plugins.profiles.business.views.ViewFilter;
import fr.paris.lutece.plugins.profiles.service.ProfilesPlugin;
import fr.paris.lutece.plugins.profiles.utils.constants.ProfilesConstants;
import fr.paris.lutece.plugins.profiles.web.views.ViewsJspBean;
import fr.paris.lutece.portal.business.rbac.RBACRole;
import fr.paris.lutece.portal.business.user.AdminUser;
import fr.paris.lutece.test.AdminUserUtils;
import fr.paris.lutece.test.LuteceTestCase;
import fr.paris.lutece.test.mocks.MockHttpServletRequest;
import jakarta.enterprise.inject.spi.CDI;

/**
 * The session scoped beans of the plugin are serialized with their state (search filter) by a session shared between instances
 */
public class ProfilesSessionBeansSerializationTest extends LuteceTestCase
{
    private static final String ROLE_SUPER_ADMIN = "super_admin";

    private static MockHttpServletRequest searchRequest( String strRight )
    {
        MockHttpServletRequest request = new MockHttpServletRequest( );
        request.setParameter( "plugin_name", ProfilesPlugin.PLUGIN_NAME );
        request.setParameter( ProfilesConstants.PARAMETER_SEARCH_IS_SEARCH, "true" );
        request.setParameter( ProfilesConstants.PARAMETER_SEARCH_KEY, "junit_key" );
        request.setParameter( ProfilesConstants.PARAMETER_SEARCH_DESCRIPTION, "junit description" );
        AdminUser user = new AdminUser( );
        user.setRoles( Map.of( ROLE_SUPER_ADMIN, new RBACRole( ROLE_SUPER_ADMIN, ROLE_SUPER_ADMIN ) ) );
        AdminUserUtils.registerAdminUserWithRight( request, user, strRight );
        return request;
    }

    private static Object contextualInstance( Object bean )
    {
        return ( bean instanceof WeldClientProxy ) ? ( (WeldClientProxy) bean ).getMetadata( ).getContextualInstance( ) : bean;
    }

    private static Object field( Class<?> clazz, Object instance, String strName ) throws Exception
    {
        Field field = clazz.getDeclaredField( strName );
        field.setAccessible( true );
        return field.get( instance );
    }

    private static Object serializeAndDeserialize( Object instance ) throws Exception
    {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream( );
        try ( ObjectOutputStream out = new ObjectOutputStream( bytes ) )
        {
            out.writeObject( instance );
        }
        try ( ObjectInputStream in = new ObjectInputStream( new ByteArrayInputStream( bytes.toByteArray( ) ) ) )
        {
            return in.readObject( );
        }
    }

    /**
     * The views bean, after a search on the list of the views
     */
    @Test
    public void testViewsBeanWithFilterIsSerializable( ) throws Exception
    {
        ViewsJspBean bean = CDI.current( ).select( ViewsJspBean.class ).get( );
        MockHttpServletRequest request = searchRequest( ViewsJspBean.RIGHT_MANAGE_VIEWS );
        bean.init( request, ViewsJspBean.RIGHT_MANAGE_VIEWS );
        bean.getManageViews( request );
        Object instance = contextualInstance( bean );
        assertNotNull( field( ViewsJspBean.class, instance, "_vFilter" ) );

        Object copy = serializeAndDeserialize( instance );

        ViewFilter filter = (ViewFilter) field( ViewsJspBean.class, copy, "_vFilter" );
        assertEquals( "junit_key", filter.getKey( ) );
        assertEquals( "junit description", filter.getDescription( ) );
        assertEquals( field( ViewsJspBean.class, instance, "_strCurrentPageIndex" ), field( ViewsJspBean.class, copy, "_strCurrentPageIndex" ) );
    }

    /**
     * The profiles bean, after a search on the list of the profiles
     */
    @Test
    public void testProfilesBeanWithFilterIsSerializable( ) throws Exception
    {
        ProfilesJspBean bean = CDI.current( ).select( ProfilesJspBean.class ).get( );
        MockHttpServletRequest request = searchRequest( ProfilesJspBean.RIGHT_MANAGE_PROFILES );
        bean.init( request, ProfilesJspBean.RIGHT_MANAGE_PROFILES );
        bean.getManageProfiles( request );
        Object instance = contextualInstance( bean );
        assertNotNull( field( ProfilesJspBean.class, instance, "_pFilter" ) );

        Object copy = serializeAndDeserialize( instance );

        ProfileFilter filter = (ProfileFilter) field( ProfilesJspBean.class, copy, "_pFilter" );
        assertEquals( "junit_key", filter.getKey( ) );
        assertEquals( "junit description", filter.getDescription( ) );
    }
}
